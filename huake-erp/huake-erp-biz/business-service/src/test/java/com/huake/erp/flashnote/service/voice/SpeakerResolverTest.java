package com.huake.erp.flashnote.service.voice;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteVoiceprintMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteVoiceprint;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.security.model.SecurityUserInfo;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;

/**
 * 认说话人姓名的规则：只和同版本声纹比；够像且比第二像的高出一截才认；一个姓名只给最像的那个；提取失败不影响逐字稿
 *
 * @since 2026-11-20
 */
class SpeakerResolverTest {

    private static final String MODEL = "campplus-zh-cn-16k-v1";
    /** 依次出现的失败：解码失败、AI 不可用、读声纹库失败 */
    private static final int FAILURE_ROUNDS = 3;

    @BeforeEach
    void login() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteVoiceprint.class);
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 100L, 7L));
    }

    @AfterEach
    void logout() {
        SecurityUtil.clearUser();
    }

    private static SpeakerResolver resolver(FlashNoteVoiceprintMapper mapper, VoiceprintExtractor extractor) {
        SpeakerResolver resolver = new SpeakerResolver();
        ReflectionTestUtils.setField(resolver, "voiceprintMapper", mapper);
        ReflectionTestUtils.setField(resolver, "extractor", extractor);
        return resolver;
    }

    private static SpeakerResolver resolver(FlashNoteVoiceprint... library) {
        FlashNoteVoiceprintMapper mapper = Mockito.mock(FlashNoteVoiceprintMapper.class);
        Mockito.when(mapper.selectList(any())).thenReturn(List.of(library));
        Mockito.when(mapper.exists(any())).thenReturn(library.length > 0);
        return resolver(mapper, Mockito.mock(VoiceprintExtractor.class));
    }

    private static FlashNoteVoiceprint person(String name, float... vector) {
        return person(MODEL, name, vector);
    }

    private static FlashNoteVoiceprint person(String model, String name, float... vector) {
        FlashNoteVoiceprint vp = new FlashNoteVoiceprint();
        vp.setUserName(name);
        vp.setFeature(new Voiceprint(vector, model, 10, 0.5, 0.05).json());
        vp.setModelVersion(model);
        return vp;
    }

    private static Voiceprint heard(float... vector) {
        return heard(MODEL, vector);
    }

    private static Voiceprint heard(String model, float... vector) {
        return new Voiceprint(unit(vector), model, 10, 0.5, 0.05);
    }

    private static float[] unit(float... v) {
        double n = 0;
        for (float x : v) {
            n += x * x;
        }
        float[] r = new float[v.length];
        for (int i = 0; i < v.length; i++) {
            r[i] = (float) (v[i] / Math.sqrt(n));
        }
        return r;
    }

    @Test
    void oneNameGoesToTheClosestSpeakerOnly() {
        SpeakerResolver resolver = resolver(person("张三", 1, 0, 0), person("李四", 0, 1, 0));
        Map<String, Voiceprint> heard = new LinkedHashMap<>();
        heard.put("发言人1", heard(0.9F, 0.1F, 0));
        heard.put("发言人2", heard(1, 0, 0));
        heard.put("发言人3", heard(0, 1, 0));
        Map<String, FlashNoteVoiceprint> names = resolver.matchNames(100L, heard);
        assertEquals("张三", names.get("发言人2").getUserName());
        assertNull(names.get("发言人1"));
        assertEquals("李四", names.get("发言人3").getUserName());
    }

    @Test
    void belowAcceptOrWithinMarginKeepsItsNumber() {
        // 0.45 不到认定线
        assertFalse(resolver(person("张三", 1, 0, 0)).matchNames(100L, Map.of("发言人1", heard(0.45F, 0.893F, 0)))
                .containsKey("发言人1"));
        // 和两个人都很像，第一名只比第二名高 0.01：不认
        SpeakerResolver close = resolver(person("张三", 1, 0, 0), person("李四", unit(0.99F, 0.14F, 0)));
        assertFalse(close.matchNames(100L, Map.of("发言人1", heard(1, 0, 0))).containsKey("发言人1"));
    }

    @Test
    void onlySameModelVersionIsCompared() {
        FlashNoteVoiceprintMapper mapper = Mockito.mock(FlashNoteVoiceprintMapper.class);
        Mockito.when(mapper.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNoteVoiceprint> query = call.getArgument(0);
            assertTrue(query.getSqlSegment().contains("model_version IN"));
            assertTrue(query.getParamNameValuePairs().containsValue(MODEL));
            return List.of();
        });
        assertTrue(resolver(mapper, null).matchNames(100L, Map.of("发言人1", heard(1, 0, 0))).isEmpty());
    }

    @Test
    void eachSpeakerIsComparedOnlyWithItsOwnModelVersion() {
        // 滚动发布：发言人1 由旧模型提取、发言人2 由新模型提取，维度相同；张三只登记过旧版声纹
        SpeakerResolver resolver = resolver(person("old-v0", "张三", 1, 0, 0));
        Map<String, Voiceprint> heard = new LinkedHashMap<>();
        heard.put("发言人1", heard("new-v2", 1, 0, 0));
        heard.put("发言人2", heard("old-v0", 1, 0, 0));
        Map<String, FlashNoteVoiceprint> names = resolver.matchNames(100L, heard);
        assertNull(names.get("发言人1"));
        assertEquals("张三", names.get("发言人2").getUserName());
    }

    @Test
    void brokenLibraryRowIsSkipped() {
        FlashNoteVoiceprint broken = person("李四", 0, 1, 0);
        broken.setFeature("[\"x\"");
        SpeakerResolver resolver = resolver(broken, person("张三", 1, 0, 0));
        assertEquals("张三", resolver.matchNames(100L, Map.of("发言人1", heard(1, 0, 0))).get("发言人1").getUserName());
    }

    @Test
    void duplicateInternalSamplesDoNotCompeteWithEachOther() {
        FlashNoteVoiceprint first = person("张三", 1, 0, 0);
        first.setUserId(7L);
        FlashNoteVoiceprint second = person("旧名", 1, 0, 0);
        second.setUserId(7L);
        var match = resolver(first, second).matchNames(100L, Map.of("发言人1", heard(1, 0, 0)));
        assertEquals(7L, match.get("发言人1").getUserId());
    }

    @Test
    void otherOrgIsNotMatched() {
        assertFalse(resolver(person("张三", 1, 0, 0)).matchNames(null, Map.of("发言人1", heard(1, 0, 0))).containsKey("发言人1"));
    }

    @Test
    void resolvesWithModelSpeakersAndNamesKnownVoices() throws Exception {
        FlashNoteVoiceprintMapper mapper = Mockito.mock(FlashNoteVoiceprintMapper.class);
        FlashNoteVoiceprint zhang = person("张三", 1, 0, 0);
        zhang.setUserId(8L);
        Mockito.when(mapper.selectList(any())).thenReturn(List.of(zhang));
        Mockito.when(mapper.exists(any())).thenReturn(true);
        VoiceprintExtractor extractor = Mockito.mock(VoiceprintExtractor.class);
        FlashNote note = note();
        Mockito.when(extractor.ofSpeakers(Mockito.eq(note), anyMap())).thenAnswer(call -> {
            Map<String, List<int[]>> ranges = call.getArgument(1);
            assertEquals(List.of("发言人1", "发言人2"), List.copyOf(ranges.keySet()));
            assertEquals(2, ranges.get("发言人1").size(), "没标说话人的句子归到发言人1");
            assertArrayEquals(new int[]{2000, 3000}, ranges.get("发言人1").get(1));
            return Map.of("发言人2", heard(1, 0, 0));
        });
        SpeakerResolver.Result result = resolver(mapper, extractor).resolve(note, List.of(
                new AsrSegment("发言人1", 0, 1000, "你好"), new AsrSegment("发言人2", 1000, 2000, "再见"),
                new AsrSegment(null, 2000, 3000, "嗯")));
        assertEquals(List.of("发言人1", "发言人2", "发言人1"), result.keys());
        assertFalse(result.speakers().get(0).known());
        assertEquals("张三", result.speakers().get(1).displayName());
        assertEquals(8L, result.speakers().get(1).userId());
    }

    @Test
    void emptyLibrarySkipsExtraction() throws Exception {
        VoiceprintExtractor extractor = Mockito.mock(VoiceprintExtractor.class);
        SpeakerResolver resolver = resolver(Mockito.mock(FlashNoteVoiceprintMapper.class), extractor);
        assertEquals("发言人2", resolver.resolve(note(), List.of(new AsrSegment("发言人2", 0, 3000, "嗯"))).speakers().get(0).displayName());
        Mockito.verifyNoInteractions(extractor);
    }

    @Test
    void untimedTranscriptIsOneSpeakerOverTheWholeRecording() {
        Map<String, List<int[]>> ranges = SpeakerResolver.rangesBySpeaker(List.of(new AsrSegment(null, 0, null, "全文")));
        assertArrayEquals(new int[]{0, Integer.MAX_VALUE}, ranges.get("发言人1").get(0));
        // 落库后缺的结束时间读回来是 0，同样按整段
        assertArrayEquals(new int[]{0, Integer.MAX_VALUE},
                SpeakerResolver.rangesBySpeaker(List.of(new AsrSegment("发言人1", 0, 0, "全文"))).get("发言人1").get(0));
        // 有时间信息时，个别缺结束时间的句子不取样
        Map<String, List<int[]>> timed = SpeakerResolver.rangesBySpeaker(List.of(
                new AsrSegment("发言人1", 0, 2000, "a"), new AsrSegment("发言人2", 2000, null, "b")));
        assertTrue(timed.get("发言人2").isEmpty());
        // 多人都没有时间：分不开，谁都不取样
        Map<String, List<int[]>> untimed = SpeakerResolver.rangesBySpeaker(List.of(
                new AsrSegment("发言人1", null, null, "a"), new AsrSegment("发言人2", null, null, "b")));
        assertTrue(untimed.get("发言人1").isEmpty());
        assertTrue(untimed.get("发言人2").isEmpty());
    }

    @Test
    void overlappingSpeechIsLeftOutOfBothSpeakers() {
        // 发言人1 说 0–10 秒，发言人2 在 6–14 秒插话：6–10 秒两人同时说，谁都不用
        Map<String, List<int[]>> ranges = SpeakerResolver.rangesBySpeaker(List.of(
                new AsrSegment("发言人1", 0, 10_000, "a"), new AsrSegment("发言人2", 6000, 14_000, "b"),
                new AsrSegment("发言人1", 20_000, 30_000, "c")));
        assertArrayEquals(new int[]{0, 6000}, ranges.get("发言人1").get(0));
        assertArrayEquals(new int[]{20_000, 30_000}, ranges.get("发言人1").get(1));
        assertEquals(1, ranges.get("发言人2").size());
        assertArrayEquals(new int[]{10_000, 14_000}, ranges.get("发言人2").get(0));
        // 被别人整段盖住：一点不剩
        assertTrue(SpeakerResolver.minus(new int[]{2000, 3000}, List.of(new int[]{0, 5000})).isEmpty());
        assertEquals(2, SpeakerResolver.minus(new int[]{0, 10_000}, List.of(new int[]{2000, 3000}, new int[]{2500, 4000})).size());
    }

    @Test
    void onePersonGoesToOneSpeakerEvenWithTemplatesOfTwoVersions() {
        FlashNoteVoiceprint oldZhang = person("old-v0", "张三", 1, 0, 0);
        oldZhang.setUserId(7L);
        FlashNoteVoiceprint newZhang = person("new-v2", "张三", 1, 0, 0);
        newZhang.setUserId(7L);
        FlashNoteVoiceprint external = person("new-v2", "7", 0, 1, 0);
        Map<String, Voiceprint> heard = new LinkedHashMap<>();
        heard.put("发言人1", heard("old-v0", 1, 0, 0));
        heard.put("发言人2", heard("new-v2", 0.98F, 0.2F, 0));
        heard.put("发言人3", heard("new-v2", 0, 1, 0));
        Map<String, FlashNoteVoiceprint> names = resolver(oldZhang, newZhang, external).matchNames(100L, heard);
        assertEquals(7L, names.get("发言人1").getUserId());
        assertNull(names.get("发言人2"), "张三已经认给了更像的发言人1");
        assertEquals("7", names.get("发言人3").getUserName(), "姓名是数字的外部人员不和账号 7 混为一人");
    }

    @Test
    void extractionOrLibraryFailureKeepsNumbers() throws Exception {
        VoiceprintExtractor extractor = Mockito.mock(VoiceprintExtractor.class);
        FlashNote note = note();
        Mockito.when(extractor.ofSpeakers(Mockito.eq(note), anyMap()))
                .thenThrow(new IOException("decode failed"))
                .thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "AI 服务暂不可用"))
                .thenReturn(Map.of("发言人2", heard(1, 0, 0)));
        FlashNoteVoiceprintMapper mapper = Mockito.mock(FlashNoteVoiceprintMapper.class);
        Mockito.when(mapper.exists(any())).thenReturn(true);
        Mockito.when(mapper.selectList(any())).thenThrow(new IllegalStateException("db down"));
        SpeakerResolver resolver = resolver(mapper, extractor);
        List<AsrSegment> segments = List.of(new AsrSegment("发言人2", 0, 1000, "继续转写"));
        for (int i = 0; i < FAILURE_ROUNDS; i++) {
            SpeakerResolver.Result result = resolver.resolve(note, segments);
            assertEquals(List.of("发言人2"), result.keys());
            assertEquals("发言人2", result.speakers().get(0).displayName());
        }
    }

    private static FlashNote note() {
        FlashNote note = new FlashNote();
        note.setNoteId(1L);
        note.setTenantId(1L);
        note.setOrgId(100L);
        return note;
    }
}
