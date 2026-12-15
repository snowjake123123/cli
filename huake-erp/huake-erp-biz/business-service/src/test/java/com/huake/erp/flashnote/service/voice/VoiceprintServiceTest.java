package com.huake.erp.flashnote.service.voice;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.dao.FlashNoteSpeakerMapper;
import com.huake.erp.flashnote.dao.FlashNoteVoiceprintMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSpeaker;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.FlashNoteTranscriptService;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import com.huake.erp.flashnote.entity.FlashNoteVoiceprint;
import com.huake.erp.flashnote.vo.resp.FlashNoteVoiceprintResp;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import java.util.Date;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** 未通过身份或朗读凭证校验时不能读取录音。 */
class VoiceprintServiceTest {
    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void deletingOwnVoiceprintAlsoErasesDeletedCopies() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteVoiceprint.class);
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new VoiceprintService();
        var library = mock(FlashNoteVoiceprintMapper.class);
        var audit = mock(FlashNoteAuditService.class);
        ReflectionTestUtils.setField(service, "voiceprintMapper", library);
        ReflectionTestUtils.setField(service, "auditService", audit);
        ReflectionTestUtils.setField(service, "permissionService", new FlashNotePermissionService());
        var sample = new FlashNoteVoiceprint();
        sample.setId(6L);
        sample.setOrgId(2L);
        sample.setTenantId(1L);
        sample.setUserId(3L);
        sample.setUserName("张三");
        sample.setSourceNoteId(7L);
        sample.setSourceSpeakerKey("发言人1");
        when(library.lockLibrary(2L, 1L)).thenReturn(2L);
        when(library.selectList(any())).thenReturn(List.of(sample));
        service.deleteMine();
        verify(library).deleteById(6L);
        verify(library).clearDeletedFeatures(1L, 2L, 3L);
        verify(audit).write(eq(7L), eq("VOICEPRINT_DELETE"), contains("张三"));
    }

    /** 朗读登记后又从云记发言人校准：来源改记这次的云记；再朗读一次又改回朗读（来源清空）。列表按最近一次的时间、标出校准过。 */
    @Test
    void calibrationRecordsLatestSourceAndTime() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteVoiceprint.class);
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new VoiceprintService();
        var library = mock(FlashNoteVoiceprintMapper.class);
        ReflectionTestUtils.setField(service, "voiceprintMapper", library);
        var read = new FlashNoteVoiceprint();
        read.setId(6L);
        read.setOrgId(2L);
        read.setUserId(3L);
        read.setUserName("张三");
        read.setModelVersion("m1");
        read.setFeature(new Voiceprint(new float[]{1F, 0F}, "m1", 10, 0.5, 0.05).json());
        read.setSampleSec(10);
        when(library.selectOne(any())).thenReturn(read);
        var sample = new Voiceprint(new float[]{0F, 1F}, "m1", 60, 0.5, 0.05);

        FlashNoteVoiceprint fromNote = ReflectionTestUtils.invokeMethod(service, "save", 2L, 3L, "张三", null, "INTERNAL", sample, 7L, "发言人2");
        assertEquals(7L, fromNote.getSourceNoteId());
        assertEquals("发言人2", fromNote.getSourceSpeakerKey());
        assertEquals(70, fromNote.getSampleSec());
        FlashNoteVoiceprint reread = ReflectionTestUtils.invokeMethod(service, "save", 2L, 3L, "张三", null, "INTERNAL", sample, null, null);
        assertNull(reread.getSourceNoteId());
        assertNull(reread.getSourceSpeakerKey());
        verify(library, times(2)).update(eq(read), any());

        reread.setCreateTime(new Date(1_000L));
        reread.setUpdateTime(new Date(1_000L));
        FlashNoteVoiceprintResp first = ReflectionTestUtils.invokeMethod(VoiceprintService.class, "toResp", reread);
        assertFalse(first.getCalibrated());
        reread.setUpdateTime(new Date(61_000L));
        FlashNoteVoiceprintResp later = ReflectionTestUtils.invokeMethod(VoiceprintService.class, "toResp", reread);
        assertTrue(later.getCalibrated());
        assertEquals(DateUtil.formatDateTime(new Date(61_000L)), later.getUpdateTime());
    }

    @Test
    void rejectsInvalidPhraseBeforeOpeningAudio() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var audio = mock(MultipartFile.class);
        var people = mock(VoiceprintPeopleService.class);
        var verifier = mock(VoiceprintPhraseVerifier.class);
        var service = new VoiceprintService();
        ReflectionTestUtils.setField(service, "phraseVerifier", verifier);
        ReflectionTestUtils.setField(service, "peopleService", people);
        doThrow(new ServiceException(FlashNoteErrorCode.PHRASE_EXPIRED)).when(verifier).peek("expired");

        assertThrows(ServiceException.class, () -> service.registerMine(audio, "expired"));
        verify(verifier).peek("expired");
        verifyNoInteractions(audio, people);
    }

    /** 个人中心读取被切换用户的声纹，原账号的样本不进入查询范围。 */
    @Test
    void mineQueriesSwitchedUser() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteVoiceprint.class);
        var target = SecurityUserInfo.build(1L, 2L, 99L);
        target.setOriginalUser(SecurityUserInfo.build(1L, 2L, 3L));
        SecurityUtil.setUser(target);
        var service = new VoiceprintService();
        var library = mock(FlashNoteVoiceprintMapper.class);
        ReflectionTestUtils.setField(service, "voiceprintMapper", library);
        ReflectionTestUtils.setField(service, "permissionService", new FlashNotePermissionService());
        when(library.selectOne(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNoteVoiceprint> query = call.getArgument(0);
            assertTrue(query.getSqlSegment().contains("user_id ="));
            assertTrue(query.getParamNameValuePairs().containsValue(99L));
            assertFalse(query.getParamNameValuePairs().containsValue(3L));
            return null;
        });
        assertNull(service.mine());
        verify(library).selectOne(any());
    }

    /** 提取期间发言人被改绑（内部员工）或被改名（外部人员）：不把这段声音登记给别人，整次回滚，提示刷新。 */
    @Test
    void speakerChangedDuringExtractionIsRejected() throws Exception {
        assertRejected(new PersonResolver.Person(10L, "张三", PersonResolver.INTERNAL),
                speaker(10L, "张三", PersonResolver.INTERNAL), speaker(20L, "李四", PersonResolver.INTERNAL), true);
        assertRejected(new PersonResolver.Person(null, "王五", PersonResolver.EXTERNAL),
                speaker(null, "王五", PersonResolver.EXTERNAL), speaker(null, "赵六", PersonResolver.EXTERNAL), true);
    }

    /** 调用方确认的人和说话人此刻的绑定对不上（两次请求之间被别人改了）：提取前就拒绝。 */
    @Test
    void speakerAlreadyReboundBeforeExtractionIsRejected() throws Exception {
        assertRejected(new PersonResolver.Person(10L, "张三", PersonResolver.INTERNAL),
                speaker(20L, "李四", PersonResolver.INTERNAL), null, false);
    }

    /** 账号没有姓名：登记了也认不出名字，提取前就拒绝。 */
    @Test
    void accountWithoutNameIsRejected() throws Exception {
        assertRejected(new PersonResolver.Person(10L, null, PersonResolver.INTERNAL),
                speaker(10L, null, PersonResolver.INTERNAL), null, false, " ", FlashNoteErrorCode.ACCOUNT_NAME_MISSING);
    }

    private static void assertRejected(PersonResolver.Person confirmed, FlashNoteSpeaker before, FlashNoteSpeaker after,
                                       boolean extracts) throws Exception {
        assertRejected(confirmed, before, after, extracts, "张三", FlashNoteErrorCode.SPEAKER_CHANGED);
    }

    private static void assertRejected(PersonResolver.Person confirmed, FlashNoteSpeaker before, FlashNoteSpeaker after,
                                       boolean extracts, String accountName, com.huake.erp.model.base.response.ErrorCodeModel expected)
            throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteSpeaker.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteVoiceprint.class);
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new VoiceprintService();
        var permissions = mock(FlashNotePermissionService.class);
        var speakers = mock(FlashNoteSpeakerMapper.class);
        var library = mock(FlashNoteVoiceprintMapper.class);
        var transcripts = mock(FlashNoteTranscriptService.class);
        var extractor = mock(VoiceprintExtractor.class);
        var persons = mock(PersonResolver.class);
        var tx = mock(org.springframework.transaction.PlatformTransactionManager.class);
        when(tx.getTransaction(any())).thenReturn(new org.springframework.transaction.support.SimpleTransactionStatus());
        ReflectionTestUtils.setField(service, "permissionService", permissions);
        ReflectionTestUtils.setField(service, "speakerMapper", speakers);
        ReflectionTestUtils.setField(service, "voiceprintMapper", library);
        ReflectionTestUtils.setField(service, "transcriptService", transcripts);
        ReflectionTestUtils.setField(service, "extractor", extractor);
        ReflectionTestUtils.setField(service, "personResolver", persons);
        var people = mock(VoiceprintPeopleService.class);
        when(people.choose(any(), any())).thenReturn(new VoiceprintPeopleService.Chosen(10L, accountName, null));
        ReflectionTestUtils.setField(service, "peopleService", people);
        ReflectionTestUtils.setField(service, "transactionManager", tx);
        var note = new FlashNote();
        note.setNoteId(7L);
        note.setTenantId(1L);
        note.setOrgId(2L);
        when(permissions.loadEditable(7L)).thenReturn(note);
        when(persons.resolve(2L, confirmed.userId(), confirmed.userId() == null ? confirmed.name() : null)).thenReturn(confirmed);
        when(library.lockLibrary(2L, 1L)).thenReturn(2L);
        when(speakers.selectOne(any())).thenReturn(before, after);
        var line = new FlashNoteTranscript();
        line.setSpeakerKey("发言人1");
        line.setStartMs(0);
        line.setEndMs(5000);
        when(transcripts.list(7L)).thenReturn(List.of(line));
        when(extractor.ofSpeakers(eq(note), any())).thenReturn(Map.of("发言人1",
                new Voiceprint(new float[]{1F, 0F}, "m1", 5, 0.5, 0.05)));

        assertEquals(expected, assertThrows(ServiceException.class, () -> service.registerFromSpeaker(
                7L, "发言人1", confirmed.userId(), confirmed.userId() == null ? confirmed.name() : null)).getResultCode());
        verify(library, never()).insert(any(FlashNoteVoiceprint.class));
        verify(speakers, never()).update(any(), any());
        if (extracts) {
            verify(tx).rollback(any());
        } else {
            verifyNoInteractions(extractor, tx);
        }
    }

    private static FlashNoteSpeaker speaker(Long userId, String name, String type) {
        var speaker = new FlashNoteSpeaker();
        speaker.setId(5L);
        speaker.setNoteId(7L);
        speaker.setSpeakerKey("发言人1");
        speaker.setUserId(userId);
        speaker.setDisplayName(name);
        speaker.setSpeakerType(type);
        return speaker;
    }
}
