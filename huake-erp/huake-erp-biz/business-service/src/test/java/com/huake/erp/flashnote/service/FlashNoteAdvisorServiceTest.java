package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteAdvisorMapper;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteAdvisor;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 智能顾问走 jh-ai 异步任务：提交、查询时取结果、失败留原因；历史建议只使用共同可读的共享笔记，读取时仍验证引用。 */
class FlashNoteAdvisorServiceTest {
    private final FlashNoteAdvisorService service = new FlashNoteAdvisorService();
    private final FlashNoteMapper notes = mock(FlashNoteMapper.class);
    private final FlashNoteAdvisorMapper advisors = mock(FlashNoteAdvisorMapper.class);
    private final FlashNoteAdvisorWriter writer = mock(FlashNoteAdvisorWriter.class);
    private final FlashNotePermissionService permission = mock(FlashNotePermissionService.class);
    private final FlashNoteSummaryService summaries = mock(FlashNoteSummaryService.class);
    private final JhAiFlashNoteEngine engine = mock(JhAiFlashNoteEngine.class);
    private final FlashNote note = new FlashNote();

    /** 初始化顾问生成、写入与权限替身。 */
    @BeforeEach
    void setup() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNote.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNoteAdvisor.class);
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "advisorWriter", writer);
        ReflectionTestUtils.setField(service, "advisorMapper", advisors);
        ReflectionTestUtils.setField(service, "permissionService", permission);
        ReflectionTestUtils.setField(service, "summaryService", summaries);
        ReflectionTestUtils.setField(service, "transcriptService", mock(FlashNoteTranscriptService.class));
        ReflectionTestUtils.setField(service, "engine", engine);
        note.setNoteId(1L);
        note.setTenantId(11L);
        note.setOrgId(22L);
        note.setCreateBy(33L);
        note.setTitle("报价");
        when(permission.loadViewable(1L)).thenReturn(note);
        when(summaries.get(1L)).thenReturn(new FlashNoteSummary());
    }

    @Test
    void noFallbackToUnrelatedHistory() {
        when(notes.exists(any())).thenReturn(true);
        FlashNote unrelated = new FlashNote();
        unrelated.setNoteId(2L);
        unrelated.setTitle("出差");
        when(notes.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNote> query = call.getArgument(0);
            assertTrue(query.getSqlSegment().contains("p.user_id != fn_note.create_by"));
            assertTrue(query.getSqlSegment().contains("NOT EXISTS"));
            return List.of(unrelated);
        });
        assertTrue(service.knowledge(note, new FlashNoteSummary()).isEmpty());
    }

    /** 提交任务后在同一请求里查到完成：保存结果并返回建议。 */
    @Test
    void generateSubmitsTaskAndReturnsFinishedAdvice() {
        when(engine.submitAdvice(eq(note), any(), any(), any())).thenReturn("t1");
        FlashNoteAdvisor done = new FlashNoteAdvisor();
        done.setNoteId(1L);
        done.setGeneratedAt(new Date());
        when(advisors.selectOne(any())).thenReturn(null, running("t1"), done);
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(task("SUCCEEDED", "{\"nextSteps\":[\"先报价\"]}"));
        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        when(permission.currentUserId()).thenReturn(33L);

        service.generate(1L);

        verify(writer).start(eq(1L), eq("t1"), eq("[]"));
        verify(writer).finish(any(), saved.capture());
        done.setResultJson(saved.getValue());
        when(advisors.selectOne(any())).thenReturn(done);
        Map<String, Object> view = service.stored(1L);
        assertEquals(List.of("先报价"), view.get("nextSteps"));
        assertEquals(1L, ((Number) view.get("noteId")).longValue());
    }

    /** 已有任务在生成：不再提交（不重复扣积分），接着等这个任务。 */
    @Test
    void generateDoesNotResubmitWhileRunning() {
        FlashNoteAdvisor done = new FlashNoteAdvisor();
        done.setResultJson("{\"sharedHistory\":true}");
        done.setGeneratedAt(new Date());
        when(advisors.selectOne(any())).thenReturn(running("t1"), running("t1"), done);
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(task("SUCCEEDED", "{}"));
        service.generate(1L);
        verify(engine, never()).submitAdvice(any(), any(), any(), any());
    }

    /** 提交就被拒（积分不足等）：原样提示，不记任务。 */
    @Test
    void rejectedSubmitShowsReason() {
        when(engine.submitAdvice(eq(note), any(), any(), any()))
                .thenThrow(new JhAiException(JhAiException.POINTS_NOT_ENOUGH, "企业 AI 积分不足"));
        ServiceException e = assertThrows(ServiceException.class, () -> service.generate(1L));
        assertTrue(String.valueOf(e.getArgs()[0]).contains("积分不足"));
        verify(writer, never()).start(any(), any(), any());
    }

    /** 任务失败：记下原因、原建议不动；生成请求直接报这个原因，查询时带 error 和原建议。 */
    @Test
    void failedTaskKeepsOldAdviceAndShowsReason() {
        FlashNoteAdvisor pending = running("t1");
        pending.setResultJson("{\"sharedHistory\":true,\"risks\":[\"旧\"]}");
        pending.setGeneratedAt(new Date());
        FlashNoteAdvisor failed = new FlashNoteAdvisor();
        failed.setResultJson(pending.getResultJson());
        failed.setGeneratedAt(pending.getGeneratedAt());
        failed.setTaskError("AI 服务繁忙");
        when(advisors.selectOne(any())).thenReturn(pending, failed);
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(new JhAiFlashNoteEngine.ChatTask("FAILED", "", "AI_UNAVAILABLE", "AI 服务繁忙"));

        Map<String, Object> view = service.stored(1L);

        verify(writer).fail(pending, "AI 服务繁忙");
        assertEquals("AI 服务繁忙", view.get("error"));
        assertEquals(List.of("旧"), view.get("risks"));
    }

    /** 这次提交的任务在等待中失败：生成请求直接报原因。 */
    @Test
    void generateReportsTaskFailure() {
        when(engine.submitAdvice(eq(note), any(), any(), any())).thenReturn("t1");
        FlashNoteAdvisor failed = new FlashNoteAdvisor();
        failed.setTaskError("企业 AI 积分不足");
        when(advisors.selectOne(any())).thenReturn(null, running("t1"), failed);
        when(engine.fetchAdviceTask(note, "t1"))
                .thenReturn(new JhAiFlashNoteEngine.ChatTask("FAILED", "", "AI_POINTS_NOT_ENOUGH", "企业 AI 积分不足"));
        ServiceException e = assertThrows(ServiceException.class, () -> service.generate(1L));
        assertEquals("企业 AI 积分不足", e.getArgs()[0]);
    }

    /** 还在生成：返回 generating；查不到任务（jh-ai 暂时连不上）也当生成中，不记失败。 */
    @Test
    void runningTaskReportsGenerating() {
        when(advisors.selectOne(any())).thenReturn(running("t1"));
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(task("RUNNING", ""));
        assertEquals(Map.of("generating", true), service.stored(1L));
        when(engine.fetchAdviceTask(note, "t1")).thenThrow(JhAiException.unavailable(null));
        assertEquals(Map.of("generating", true), service.stored(1L));
        verify(writer, never()).fail(any(), anyString());
    }

    /** 任务一直没结束：超过上限记为超时，可以重新生成。 */
    @Test
    void stuckTaskTimesOut() {
        FlashNoteAdvisor stuck = running("t1");
        stuck.setTaskTime(new Date(System.currentTimeMillis() - 36 * 60 * 1000L));
        when(advisors.selectOne(any())).thenReturn(stuck);
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(task("RUNNING", ""));
        service.stored(1L);
        verify(writer).fail(stuck, "生成超时，请重新生成");
    }

    /** 模型输出不是 JSON：记为格式有误。 */
    @Test
    void invalidOutputIsRecordedAsFormatError() {
        FlashNoteAdvisor pending = running("t1");
        when(advisors.selectOne(any())).thenReturn(pending);
        when(engine.fetchAdviceTask(note, "t1")).thenReturn(task("SUCCEEDED", "{不是 JSON"));
        service.stored(1L);
        verify(writer).fail(eq(pending), eq("AI 返回的建议格式有误，请重新生成"));
    }

    /** 验证发给 AI 的业务上下文仅含类型标签。 */
    @Test
    void promptContainsOnlyBusinessTypeLabel() {
        note.setContextType("CUSTOMER");
        note.setContextName("仅授权可见的客户全名");
        when(engine.submitAdvice(eq(note), any(), any(), any())).thenReturn("t1");
        when(advisors.selectOne(any())).thenReturn(null, new FlashNoteAdvisor());
        service.generate(1L);
        var prompt = ArgumentCaptor.forClass(String.class);
        verify(engine).submitAdvice(eq(note), any(), prompt.capture(), any());
        assertTrue(prompt.getValue().contains("业务：客户\n"));
        assertFalse(prompt.getValue().contains(note.getContextName()));
    }

    @Test
    void hidesEntireLegacyOrRevokedAdvice() {
        FlashNoteAdvisor cached = new FlashNoteAdvisor();
        cached.setResultJson("{\"references\":[{\"noteId\":2}]}");
        when(notes.exists(any())).thenReturn(true);
        when(advisors.selectOne(any())).thenReturn(cached);
        assertNull(service.stored(1L));
        cached.setResultJson("{\"sharedHistory\":true,\"references\":[{\"noteId\":2}]}");
        when(notes.selectCount(any())).thenReturn(0L);
        assertNull(service.stored(1L));
    }

    private static FlashNoteAdvisor running(String taskId) {
        FlashNoteAdvisor row = new FlashNoteAdvisor();
        row.setId(5L);
        row.setNoteId(1L);
        row.setTaskId(taskId);
        row.setTaskRefs("[]");
        row.setTaskTime(new Date());
        return row;
    }

    private static JhAiFlashNoteEngine.ChatTask task(String status, String content) {
        return new JhAiFlashNoteEngine.ChatTask(status, content, null, null);
    }
}
