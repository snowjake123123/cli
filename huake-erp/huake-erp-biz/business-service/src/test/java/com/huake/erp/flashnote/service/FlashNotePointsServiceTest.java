package com.huake.erp.flashnote.service;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.vo.resp.FlashNotePointsResp;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 预计消耗含边录边转；够不够只看录完后整理（整段转写 + 纪要），开始录音按整理 1 分钟判断。 */
class FlashNotePointsServiceTest {

    private final JhAiFlashNoteEngine engine = mock(JhAiFlashNoteEngine.class);
    private final FlashNoteConfigService config = mock(FlashNoteConfigService.class);

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void finalShortComparesBalanceWithFinalProcessingOnly() {
        FlashNotePointsService service = service();
        when(engine.balance(any())).thenReturn(9L);
        FlashNotePointsResp enough = service.overview(0);
        assertEquals(13, enough.getEstimate());
        assertFalse(enough.getFinalShort());

        when(engine.balance(any())).thenReturn(8L);
        assertTrue(service.overview(30).getFinalShort());
        // 同一分钟的整理费用走缓存，不再调 jh-ai 预估
        verify(engine, times(1)).estimateFile(any(), eq(60));
    }

    @Test
    void beforeStartSkipsLiveEstimateAndLiveEstimateFailureKeepsTheCheck() {
        FlashNotePointsService service = service();
        when(engine.balance(any())).thenReturn(8L);
        FlashNotePointsResp start = service.beforeStart();
        assertEquals(8, start.getBalance());
        assertTrue(start.getFinalShort());
        verify(engine, never()).estimateLive(any(), anyInt());

        when(engine.estimateLive(any(), anyInt())).thenThrow(new JhAiException(JhAiException.SCENE_UNAVAILABLE, "该 AI 功能暂未开通"));
        FlashNotePointsResp recording = service.overview(30);
        assertTrue(recording.getFinalShort());
        assertNull(recording.getEstimate());
    }

    @Test
    void platformUnavailableDoesNotBlockRecording() {
        FlashNotePointsService service = service();
        when(engine.balance(any())).thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "AI 服务暂不可用"));
        FlashNotePointsResp start = service.beforeStart();
        assertNull(start.getBalance());
        assertNull(start.getFinalShort());
    }

    private FlashNotePointsService service() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        FlashNotePointsService service = new FlashNotePointsService();
        ReflectionTestUtils.setField(service, "engine", engine);
        ReflectionTestUtils.setField(service, "configService", config);
        when(config.isLiveTranscribe()).thenReturn(true);
        when(engine.estimateFile(any(), eq(60))).thenReturn(4L);
        when(engine.estimateLive(any(), eq(60))).thenReturn(4L);
        when(engine.estimateSummary(any(), anyInt())).thenReturn(5L);
        return service;
    }
}
