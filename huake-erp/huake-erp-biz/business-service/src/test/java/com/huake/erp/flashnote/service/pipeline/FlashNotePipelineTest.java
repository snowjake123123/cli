package com.huake.erp.flashnote.service.pipeline;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNoteMeetingWriter;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.FlashNoteSummaryService;
import com.huake.erp.flashnote.service.FlashNoteTranscriptService;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.media.FlashNoteMediaException;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.flashnote.service.voice.SpeakerResolver;
import com.huake.erp.model.system.entity.SysFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 处理流水线的关键规则：认领不到就不处理；转写没结束只是稍后再看；AI 明确拒绝直接失败、暂不可用则退避重试、
 * 重试用尽才失败；转写成功后入库并推进。
 *
 * @since 2026-11-20
 */
class FlashNotePipelineTest {
    private final FlashNoteMapper mapper = Mockito.mock(FlashNoteMapper.class);
    private final JhAiFlashNoteEngine engine = Mockito.mock(JhAiFlashNoteEngine.class);
    private final SpeakerResolver speakerResolver = Mockito.mock(SpeakerResolver.class);
    private final FlashNoteTranscriptService transcriptService = Mockito.mock(FlashNoteTranscriptService.class);
    private final FlashNoteAuditService auditService = Mockito.mock(FlashNoteAuditService.class);
    private final ThreadPoolTaskExecutor executor = Mockito.mock(ThreadPoolTaskExecutor.class);
    private final FlashNoteStorage storage = Mockito.mock(FlashNoteStorage.class);
    private final FlashNoteMediaService media = Mockito.mock(FlashNoteMediaService.class);
    private final FlashNoteSummaryService summaryService = Mockito.mock(FlashNoteSummaryService.class);
    private final FlashNoteMeetingWriter meetingWriter = Mockito.mock(FlashNoteMeetingWriter.class);
    private FlashNotePipeline pipeline;

    @BeforeEach
    void setUp() throws Exception {
        pipeline = new FlashNotePipeline();
        set("flashNoteMapper", mapper);
        set("engine", engine);
        set("speakerResolver", speakerResolver);
        set("transcriptService", transcriptService);
        set("auditService", auditService);
        set("flashNoteExecutor", executor);
        set("storage", storage);
        set("mediaService", media);
        set("summaryService", summaryService);
        set("meetingWriter", meetingWriter);
        TransactionTemplate tx = Mockito.mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(call -> ((TransactionCallback<?>) call.getArgument(0)).doInTransaction(null));
        set("transactionTemplate", tx);
        set("enabled", true);
    }

    private void set(String name, Object value) throws Exception {
        Field f = FlashNotePipeline.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(pipeline, value);
    }

    private FlashNote note(String status, int retried) {
        FlashNote note = new FlashNote();
        note.setNoteId(7L);
        note.setTenantId(1L);
        note.setOrgId(2L);
        note.setCreateBy(3L);
        note.setStatus(status);
        note.setRetryCount(retried);
        note.setStageTime(new Date());
        note.setAsrTaskId("task-1");
        note.setAudioFileId(9L);
        when(mapper.activeCreator(note)).thenReturn(true);
        when(mapper.selectForTask(7L)).thenReturn(note);
        return note;
    }

    /** 视频抽出 mp3 后存成正式录音，和推进阶段在同一事务里登记关联，之后才删临时目录里的原视频。 */
    @Test
    void videoSourceBecomesRegisteredMp3() throws Exception {
        FlashNote note = source("temp/private/flash-note/1/2/v.mp4");
        Path mp3 = Files.createTempFile("pipeline-", ".mp3");
        when(media.extractAudio(anyString(), anyLong())).thenReturn(new FlashNoteMediaService.Extracted(mp3.toFile(), 60));
        SysFile file = file();
        when(storage.store(mp3, "周会.mp3")).thenReturn(file);
        when(mapper.audioReady(note, 99L, 60)).thenReturn(1);
        pipeline.process(7L);
        verify(storage).relate(file, 7L);
        verify(storage).delete("temp/private/flash-note/1/2/v.mp4");
        assertFalse(Files.exists(mp3));
    }

    /** wav 转 mp3 失败时原样登记 wav（它可以直接转写），不算处理失败。 */
    @Test
    void wavConversionFailureKeepsOriginal() throws Exception {
        FlashNote note = source("temp/private/flash-note/1/2/r.wav");
        when(media.extractAudio(anyString(), anyLong())).thenThrow(new FlashNoteMediaException("音视频处理失败", null));
        Path wav = Files.createTempFile("pipeline-", ".wav");
        when(storage.download("temp/private/flash-note/1/2/r.wav")).thenReturn(wav);
        SysFile file = file();
        when(storage.store(wav, "周会.wav")).thenReturn(file);
        when(mapper.audioReady(eq(note), eq(99L), any())).thenReturn(1);
        pipeline.process(7L);
        verify(storage).relate(file, 7L);
        verify(storage).delete("temp/private/flash-note/1/2/r.wav");
        verify(mapper, never()).failed(any(), anyString());
    }

    /** 别的实例已推进（或云记已删）：本次存的录音不关联（留给孤儿清理），原文件留给推进成功的那次处理。 */
    @Test
    void lostRaceDiscardsStoredAudio() throws Exception {
        FlashNote note = source("temp/private/flash-note/1/2/a.mp3");
        Path mp3 = Files.createTempFile("pipeline-", ".mp3");
        when(storage.download("temp/private/flash-note/1/2/a.mp3")).thenReturn(mp3);
        SysFile file = file();
        when(storage.store(mp3, "周会.mp3")).thenReturn(file);
        when(mapper.audioReady(eq(note), eq(99L), any())).thenReturn(0);
        pipeline.process(7L);
        verify(storage, never()).relate(any(), any());
        verify(storage, never()).delete("temp/private/flash-note/1/2/a.mp3");
    }

    /** 原文件已被临时目录清理：给出能看懂的原因，不去转码。 */
    @Test
    void expiredSourceExplainsWhy() throws Exception {
        FlashNote note = source("temp/private/flash-note/1/2/v.mp4");
        when(storage.size("temp/private/flash-note/1/2/v.mp4")).thenReturn(-1L);
        pipeline.process(7L);
        verify(mapper, never()).retryLater(any(), anyLong());
        verify(mapper).sourceLost(note, "原文件已不存在，请重新上传");
        verify(media, never()).extractAudio(anyString(), anyLong());
    }

    private FlashNote source(String key) {
        FlashNote note = note("EXTRACTING", 0);
        note.setAudioFileId(null);
        note.setSourceKey(key);
        note.setTitle("周会");
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(storage.size(key)).thenReturn(1024L);
        when(storage.fetchUrl(key)).thenReturn("https://oss.test/" + key);
        return note;
    }

    private static SysFile file() {
        SysFile file = new SysFile();
        file.setFileId(99L);
        return file;
    }

    @Test
    void notClaimedMeansAnotherInstanceIsOnIt() {
        note("SUBMITTING", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(0);
        pipeline.process(7L);
        verify(engine, never()).submitFileTask(any());
    }

    @Test
    void finishedNoteIsIgnored() {
        note("SUMMARIZED", 0);
        pipeline.process(7L);
        verify(mapper, never()).claim(any(), any(Date.class));
    }

    @Test
    void submitRecordsTaskId() {
        FlashNote note = note("SUBMITTING", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.submitFileTask(note)).thenReturn("task-9");
        pipeline.process(7L);
        verify(mapper).submitted(note, "task-9");
    }

    @Test
    void runningTaskJustWaits() {
        note("TRANSCRIBING", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.fetchFileTask(any(FlashNote.class))).thenReturn(new JhAiFlashNoteEngine.FileTask("RUNNING", List.of(), null, null));
        pipeline.process(7L);
        verify(mapper).waitFor(any(), anyLong());
        verify(mapper, never()).failed(any(), anyString());
    }

    @Test
    void unavailablePollKeepsStageRetryBudget() {
        FlashNote note = note("TRANSCRIBING", 4);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.fetchFileTask(note)).thenThrow(JhAiException.unavailable(null));
        pipeline.process(7L);
        verify(mapper).waitFor(eq(note), anyLong());
        verify(mapper, never()).retryLater(any(), anyLong());
        verify(mapper, never()).failed(any(), anyString());
    }

    @Test
    void succeededTaskIsStoredAndMovesOn() {
        FlashNote note = note("TRANSCRIBING", 0);
        List<AsrSegment> segments = List.of(new AsrSegment("发言人1", 0, 1000, "你好"));
        SpeakerResolver.Result speakers = new SpeakerResolver.Result(List.of("发言人1"), List.of());
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.fetchFileTask(any(FlashNote.class))).thenReturn(new JhAiFlashNoteEngine.FileTask("SUCCEEDED", segments, null, null));
        when(speakerResolver.resolve(note, segments)).thenReturn(speakers);
        when(transcriptService.store(note, segments, speakers)).thenReturn(true);
        pipeline.process(7L);
        verify(transcriptService).store(note, segments, speakers);
        // 入库成功后立刻叫下一步（生成纪要）
        verify(executor).execute(any(Runnable.class));
    }

    @Test
    void failedTaskFailsWithItsReason() {
        note("TRANSCRIBING", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.fetchFileTask(any(FlashNote.class)))
                .thenReturn(new JhAiFlashNoteEngine.FileTask("FAILED", List.of(), "AI_POINTS_NOT_ENOUGH", "企业 AI 积分不足，请联系管理员"));
        pipeline.process(7L);
        verify(mapper).failed(any(), eq("企业 AI 积分不足，请联系管理员"));
    }

    @Test
    void transientFailedTaskResubmitsWithBackoff() {
        note("TRANSCRIBING", 1);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.fetchFileTask(any(FlashNote.class)))
                .thenReturn(new JhAiFlashNoteEngine.FileTask("FAILED", List.of(), JhAiException.UNAVAILABLE, "AI 服务暂不可用"));
        pipeline.process(7L);
        verify(mapper).resubmit(any(), eq(20L));
        verify(mapper, never()).failed(any(), anyString());
    }

    @Test
    void rejectedByAiFailsImmediately() {
        FlashNote note = note("SUBMITTING", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.submitFileTask(note)).thenThrow(new JhAiException("AI_POINTS_NOT_ENOUGH", "企业 AI 积分不足，请联系管理员"));
        pipeline.process(7L);
        verify(mapper).failed(any(), eq("企业 AI 积分不足，请联系管理员"));
        verify(mapper, never()).retryLater(any(), anyLong());
    }

    @Test
    void unavailableAiRetriesWithBackoff() {
        FlashNote note = note("SUBMITTING", 2);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.submitFileTask(note)).thenThrow(JhAiException.unavailable(null));
        pipeline.process(7L);
        verify(mapper).retryLater(note, 240L);
        verify(mapper, never()).failed(any(), anyString());
    }

    @Test
    void retriesExhaustedThenFails() {
        FlashNote note = note("SUBMITTING", 4);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(engine.submitFileTask(note)).thenThrow(new IllegalStateException("boom"));
        pipeline.process(7L);
        verify(mapper).failed(any(), eq("处理出错"));
    }

    /** 纪要任务没完成：过一会儿再看，不占重试次数 */
    @Test
    void pendingSummaryJustWaits() {
        FlashNote note = note("TRANSCRIBED", 0);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        pipeline.process(7L);
        verify(summaryService).advance(note);
        verify(mapper).waitFor(eq(note), anyLong());
        verify(summaryService, never()).store(any(), any(), any());
    }

    /** 纪要任务完成：保存并结束 */
    @Test
    void finishedSummaryIsStored() {
        FlashNote note = note("TRANSCRIBED", 0);
        FlashNoteSummary summary = new FlashNoteSummary();
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(summaryService.advance(note)).thenReturn(summary);
        pipeline.process(7L);
        verify(summaryService).store(eq(note), eq(summary), any());
        verify(mapper, never()).waitFor(any(), anyLong());
    }

    /** 纪要任务迟迟不结束：超时失败，用户可以重新生成 */
    @Test
    void summaryOvertimeFails() {
        FlashNote note = note("TRANSCRIBED", 0);
        note.setStageTime(new Date(System.currentTimeMillis() - 2 * 3600 * 1000L));
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        pipeline.process(7L);
        verify(mapper).failed(any(), eq("生成纪要超时，请重新生成"));
        verify(summaryService, never()).advance(any());
    }

    /** 纪要任务暂时故障：退避重试 */
    @Test
    void transientSummaryFailureRetriesWithBackoff() {
        FlashNote note = note("TRANSCRIBED", 1);
        when(mapper.claim(any(), any(Date.class))).thenReturn(1);
        when(summaryService.advance(note)).thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "内部错误"));
        pipeline.process(7L);
        verify(mapper).retryLater(note, 120L);
        verify(mapper, never()).failed(any(), anyString());
    }
}
