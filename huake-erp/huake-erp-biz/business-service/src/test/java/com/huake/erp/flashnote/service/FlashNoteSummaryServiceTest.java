package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteParticipantMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteParticipant;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 纪要：长逐字稿按行分段不丢内容；生成走 jh-ai 异步任务，每轮只提交没提交的、查已提交的
 *
 * @since 2026-11-20
 */
class FlashNoteSummaryServiceTest {
    /** 拼出超过一段上限的逐字稿所用的行数 */
    private static final int LINE_COUNT = 3000;
    private static final String SUMMARY_JSON = "{\"topic\":\"寄样\",\"summary\":\"约定寄样\",\"keyPoints\":[],\"todos\":[]}";

    private final FlashNoteSummaryService service = new FlashNoteSummaryService();
    private final FlashNoteMapper notes = mock(FlashNoteMapper.class);
    private final FlashNoteTranscriptService transcripts = mock(FlashNoteTranscriptService.class);
    private final JhAiFlashNoteEngine engine = mock(JhAiFlashNoteEngine.class);
    private final FlashNote note = new FlashNote();

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteParticipant.class);
        SecurityUtil.setUser(SecurityUserInfo.build(11L, 22L, 33L));
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "participantMapper", mock(FlashNoteParticipantMapper.class));
        ReflectionTestUtils.setField(service, "transcriptService", transcripts);
        ReflectionTestUtils.setField(service, "engine", engine);
        note.setNoteId(1L);
        note.setTenantId(11L);
        note.setOrgId(22L);
        note.setCreateBy(33L);
        note.setTitle("周会");
        when(notes.summaryTasks(eq(note), any())).thenReturn(1);
        when(transcripts.text(1L)).thenReturn("张三：下周寄样\n李四：好的\n");
    }

    @AfterEach
    void tearDown() {
        SecurityUtil.clearUser();
    }

    @Test
    void shortTranscriptStaysWhole() {
        assertEquals(List.of("张三：你好\n李四：再见"), FlashNoteSummaryService.split("张三：你好\n李四：再见"));
    }

    @Test
    void longTranscriptSplitsOnLinesWithoutLoss() {
        String text = longTranscript();
        List<String> parts = FlashNoteSummaryService.split(text);
        assertTrue(parts.size() > 1);
        parts.forEach(p -> {
            assertTrue(p.length() <= 20000 + 40);
            assertTrue(p.endsWith("\n"));
        });
        assertEquals(text, String.join("", parts));
    }

    /** 第一轮提交并记下任务号；之后每轮查结果，没完成返回 null，完成了返回纪要 */
    @Test
    void submitsOnceThenPollsUntilDone() {
        when(engine.submitSummary(eq(note), anyString(), any(), eq("fn-1-sum-0"))).thenReturn("t1");
        assertNull(service.advance(note));
        verify(notes).summaryTasks(note, "{\"fn-1-sum-0\":\"t1\"}");
        assertEquals("{\"fn-1-sum-0\":\"t1\"}", note.getSummaryTasks());

        when(engine.fetchSummaryTask(note, "t1")).thenReturn(task("RUNNING", ""));
        assertNull(service.advance(note));
        when(engine.fetchSummaryTask(note, "t1")).thenReturn(task("SUCCEEDED", SUMMARY_JSON));
        FlashNoteSummary summary = service.advance(note);
        assertEquals("寄样", summary.getTopic());
        verify(engine, times(1)).submitSummary(any(), any(), any(), any());
    }

    /** 逐字稿较长：各段同时提交，全部完成后才提交合并任务 */
    @Test
    void longTranscriptSubmitsAllPartsThenMerges() {
        String text = longTranscript();
        int parts = FlashNoteSummaryService.split(text).size();
        when(transcripts.text(1L)).thenReturn(text);
        when(engine.submitSummary(eq(note), anyString(), any(), startsWith("fn-1-sum-0-p")))
                .thenAnswer(call -> "t-" + call.getArgument(3, String.class));
        assertNull(service.advance(note));
        verify(engine, times(parts)).submitSummary(eq(note), anyString(), any(), startsWith("fn-1-sum-0-p"));
        verify(engine, never()).submitSummary(any(), any(), any(), eq("fn-1-sum-0-all"));

        when(engine.fetchSummaryTask(eq(note), startsWith("t-fn-1-sum-0-p"))).thenReturn(task("SUCCEEDED", SUMMARY_JSON));
        when(engine.submitSummary(eq(note), anyString(), any(), eq("fn-1-sum-0-all"))).thenReturn("t-all");
        assertNull(service.advance(note));
        verify(engine).submitSummary(eq(note), startsWith("下面是一次较长沟通"), any(), eq("fn-1-sum-0-all"));

        when(engine.fetchSummaryTask(note, "t-all")).thenReturn(task("SUCCEEDED", SUMMARY_JSON));
        assertEquals("寄样", service.advance(note).getTopic());
    }

    /** AI 平台暂时故障：清掉任务号（下次按原幂等键重提，不重复扣积分），交给流水线按「暂不可用」重试 */
    @Test
    void transientFailureClearsTaskForRetry() {
        note.setSummaryTasks("{\"fn-1-sum-0\":\"t1\"}");
        when(engine.fetchSummaryTask(note, "t1")).thenReturn(new JhAiFlashNoteEngine.ChatTask("FAILED", "", "AI_SYSTEM_ERROR", "内部错误"));
        JhAiException e = assertThrows(JhAiException.class, () -> service.advance(note));
        assertEquals(JhAiException.UNAVAILABLE, e.getCode());
        verify(notes).summaryTasks(eq(note), isNull());
    }

    /** 明确拒绝（积分不足等）：带原因失败，任务号不动 */
    @Test
    void rejectedTaskFailsWithReason() {
        note.setSummaryTasks("{\"fn-1-sum-0\":\"t1\"}");
        when(engine.fetchSummaryTask(note, "t1"))
                .thenReturn(new JhAiFlashNoteEngine.ChatTask("FAILED", "", "AI_POINTS_NOT_ENOUGH", "企业 AI 积分不足"));
        JhAiException e = assertThrows(JhAiException.class, () -> service.advance(note));
        assertEquals("AI_POINTS_NOT_ENOUGH", e.getCode());
        assertEquals("企业 AI 积分不足", e.getMessage());
        verify(notes, never()).summaryTasks(any(), any());
    }

    private static JhAiFlashNoteEngine.ChatTask task(String status, String content) {
        return new JhAiFlashNoteEngine.ChatTask(status, content, null, null);
    }

    private static String longTranscript() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < LINE_COUNT; i++) {
            text.append("发言人").append(i % 3 + 1).append("：这是第 ").append(i).append(" 句话，内容不重要。\n");
        }
        return text.toString();
    }
}
