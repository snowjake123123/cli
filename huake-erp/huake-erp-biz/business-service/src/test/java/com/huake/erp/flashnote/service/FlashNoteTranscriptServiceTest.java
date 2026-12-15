package com.huake.erp.flashnote.service;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import com.huake.erp.flashnote.dao.FlashNoteAuditLogMapper;
import com.huake.erp.flashnote.entity.FlashNoteAuditLog;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 边录边转：审计和计费使用同一会话前缀；每段给录完后整理留积分，留不出就结束边录边转。 */
class FlashNoteTranscriptServiceTest {

    private final FlashNoteConfigService config = mock(FlashNoteConfigService.class);
    private final JhAiFlashNoteEngine engine = mock(JhAiFlashNoteEngine.class);
    private final FlashNotePointsService points = mock(FlashNotePointsService.class);
    private final FlashNoteTranscriptService transcript = new FlashNoteTranscriptService();

    private void setUp() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        when(config.isLiveTranscribe()).thenReturn(true);
        FlashNoteConfig cfg = new FlashNoteConfig();
        cfg.setChunkSeconds(15);
        when(config.getOrCreate()).thenReturn(cfg);
        ReflectionTestUtils.setField(transcript, "configService", config);
        ReflectionTestUtils.setField(transcript, "engine", engine);
        ReflectionTestUtils.setField(transcript, "pointsService", points);
    }

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void chunkAndAuditShareScopedPrefix() {
        setUp();
        String id = "same:recording";
        // 旧版客户端不传已录时长：第 124 段（序号 123）按 123×15+1 秒推算，给录完后整理留积分
        when(points.finalCost(any(), eq(123 * 15 + 1))).thenReturn(40L);
        transcript.transcribeChunk(new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1}), id, 123, 1, null);
        FlashNoteAuditService audit = new FlashNoteAuditService();
        FlashNoteAuditLogMapper mapper = mock(FlashNoteAuditLogMapper.class);
        ReflectionTestUtils.setField(audit, "auditLogMapper", mapper);
        audit.recordLiveSession(5L, id);
        var row = ArgumentCaptor.forClass(FlashNoteAuditLog.class);
        verify(mapper).insert(row.capture());
        String prefix = row.getValue().getDetail();
        verify(engine).transcribeLiveChunk(any(), eq("mp3"), eq(1), eq(prefix), eq(123), eq(40L));
        assertTrue((prefix + "-" + Integer.MAX_VALUE).length() <= 64);
        assertNotEquals(prefix, FlashNoteAuditService.scopedLiveSession(1L, 2L, 4L, id));
        assertNotEquals(prefix, FlashNoteAuditService.scopedLiveSession(1L, 4L, 3L, id));
        assertNotEquals(prefix, FlashNoteAuditService.scopedLiveSession(4L, 2L, 3L, id));
    }

    @Test
    void pointsOnlyEnoughForFinalProcessingStopsLiveTranscription() {
        setUp();
        // 客户端传了已录时长（切后台录的长段没上传，段序号推算不准）就按它留积分
        when(points.finalCost(any(), eq(1200))).thenReturn(90L);
        when(engine.transcribeLiveChunk(any(), any(), any(), any(), eq(1), eq(90L)))
                .thenThrow(new JhAiException(JhAiException.POINTS_NOT_ENOUGH, "企业 AI 积分不足，请联系管理员"));
        // 结束会话失败（网络抖动）也照样告诉前端停止实时转写
        doThrow(new JhAiException(JhAiException.UNAVAILABLE, "AI 服务暂不可用")).when(engine).closeLiveSession(any());
        ServiceException e = assertThrows(ServiceException.class, () -> transcript.transcribeChunk(
                new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1}), "rec-1", 1, 15, 1200));
        assertEquals(FlashNoteErrorCode.LIVE_POINTS_RESERVED, e.getResultCode());
        verify(engine).closeLiveSession(FlashNoteAuditService.currentLiveSession("rec-1"));
    }

    @Test
    void retriedChunkAfterSessionReleasedStillStopsLiveTranscription() {
        setUp();
        when(points.finalCost(any(), anyInt())).thenReturn(10L);
        when(engine.transcribeLiveChunk(any(), any(), any(), any(), eq(2), eq(10L)))
                .thenThrow(new JhAiException(JhAiException.SESSION_INVALID, "录音会话无效"));
        ServiceException e = assertThrows(ServiceException.class, () -> transcript.transcribeChunk(
                new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1}), "rec-3", 2, 15, 38));
        assertEquals(FlashNoteErrorCode.LIVE_POINTS_RESERVED, e.getResultCode());
        verify(engine, never()).closeLiveSession(any());
    }

    @Test
    void estimateFailureDoesNotInterruptLiveTranscription() {
        setUp();
        when(points.finalCost(any(), anyInt())).thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "AI 服务暂不可用"));
        transcript.transcribeChunk(new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1}), "rec-2", 0, 8, 8);
        verify(engine).transcribeLiveChunk(any(), eq("mp3"), eq(8), any(), eq(0), eq(0L));
    }
}
