package com.huake.erp.flashnote.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import com.huake.erp.flashnote.service.FlashNoteConfigService;
import com.huake.erp.flashnote.service.FlashNoteIngestService;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.service.FlashNotePointsService;
import com.huake.erp.flashnote.service.pipeline.FlashNoteExecutorConfig;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.vo.resp.FlashNotePointsResp;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * APP 多分段录音上传字段名解析、预检接口与后台线程池上下文隔离测试
 *
 * @since 2026-11-20
 */
class FlashNoteControllerTest {

    @Test
    void extractsIndexedFilesInNumericOrder() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile("file_10", "p10.mp3", "audio/mpeg", new byte[]{10}));
        request.addFile(new MockMultipartFile("file_2", "p2.mp3", "audio/mpeg", new byte[]{2}));
        request.addFile(new MockMultipartFile("file_0", "p0.mp3", "audio/mpeg", new byte[]{0}));
        request.addFile(new MockMultipartFile("other", "ignore.mp3", "audio/mpeg", new byte[]{99}));

        List<MultipartFile> files = FlashNoteController.extractUploadFiles(request);
        assertEquals(List.of("p0.mp3", "p2.mp3", "p10.mp3"),
                files.stream().map(MultipartFile::getOriginalFilename).toList());
    }

    @Test
    void keepsLegacyFileFieldSupport() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1}));
        request.addFile(new MockMultipartFile("file", "b.mp3", "audio/mpeg", new byte[]{2}));

        List<MultipartFile> files = FlashNoteController.extractUploadFiles(request);
        assertEquals(List.of("a.mp3", "b.mp3"),
                files.stream().map(MultipartFile::getOriginalFilename).toList());
    }

    /** 验证录音预检使用可选对象权限并返回实时配置。 */
    @Test
    void recordPreflightChecksPermissionAndReturnsLiveConfig() {
        FlashNoteController controller = new FlashNoteController();
        FlashNotePermissionService permissionService = mock(FlashNotePermissionService.class);
        FlashNoteConfigService configService = mock(FlashNoteConfigService.class);
        FlashNotePointsService pointsService = mock(FlashNotePointsService.class);
        FlashNoteRelationService relationService = mock(FlashNoteRelationService.class);
        ReflectionTestUtils.setField(controller, "permissionService", permissionService);
        ReflectionTestUtils.setField(controller, "configService", configService);
        ReflectionTestUtils.setField(controller, "pointsService", pointsService);
        ReflectionTestUtils.setField(controller, "relationService", relationService);

        FlashNoteConfig cfg = new FlashNoteConfig();
        cfg.setTranscribeMode(FlashNoteConfigService.MODE_LIVE);
        cfg.setChunkSeconds(15);
        when(configService.getOrCreate()).thenReturn(cfg);
        FlashNotePointsResp pts = new FlashNotePointsResp();
        pts.setBalance(49790);
        pts.setFinalShort(false);
        when(pointsService.beforeStart()).thenReturn(pts);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        BaseResult<Map<String, Object>> result = controller.recordPreflight("CUSTOMER", 9527L, resp);

        verify(permissionService).require(FlashNotePermissionService.PERM_VIEW, "AI 云记");
        verify(permissionService).require(FlashNotePermissionService.PERM_RECORD, "录音");
        verify(relationService).resolveForLink("CUSTOMER", 9527L);
        assertEquals("no-store", resp.getHeader("Cache-Control"));
        assertEquals(Boolean.TRUE, result.getData().get("canRecord"));
        assertEquals("LIVE", result.getData().get("transcribeMode"));
        assertEquals(15, result.getData().get("chunkSeconds"));
        assertEquals(49790, result.getData().get("balance"));
        assertEquals(Boolean.FALSE, result.getData().get("pointsShort"));
        assertEquals(FlashNoteIngestService.MAX_PARTS, result.getData().get("maxParts"));
    }

    @Test
    void flashNoteExecutorIsolatesWorkerSecurityContextFromParentHttpThread() throws Exception {
        SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
        ThreadPoolTaskExecutor executor = new FlashNoteExecutorConfig().flashNoteExecutor();
        executor.initialize();
        try {
            SecurityUserInfo parent = SecurityUserInfo.build(1L, 2L, 3L);
            parent.setOriginalUser(SecurityUserInfo.build(1L, 2L, 3L));
            SecurityUtil.setUser(parent);

            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<Object> workerInitialAuth = new AtomicReference<>();
            executor.execute(() -> {
                workerInitialAuth.set(SecurityContextHolder.getContext().getAuthentication());
                SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
                SecurityUtil.clearUser();
                latch.countDown();
            });
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertNull(workerInitialAuth.get());
            assertSame(parent, SecurityUtil.authenticatedOrgUser());
        } finally {
            executor.shutdown();
            SecurityUtil.clearUser();
            SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_THREADLOCAL);
        }
    }

    /** 账号 ID 优先于组织用户 ID，缺少账号信息时使用用户 ID。 */
    @Test
    void distinguishesAccountAndOrganizationSwitches() {
        var target = SecurityUserInfo.build(1L, 2L, 99L);
        var original = SecurityUserInfo.build(1L, 7L, 3L);
        assertFalse(FlashNotePermissionService.isSwitchedAccount(null));
        assertFalse(FlashNotePermissionService.isSwitchedAccount(target));
        target.setOriginalUser(original);
        assertTrue(FlashNotePermissionService.isSwitchedAccount(target));
        original.setAccountId(12L);
        assertTrue(FlashNotePermissionService.isSwitchedAccount(target));
        target.setAccountId(12L);
        assertFalse(FlashNotePermissionService.isSwitchedAccount(target));
        target.setAccountId(13L);
        target.setUserId(original.getUserId());
        assertTrue(FlashNotePermissionService.isSwitchedAccount(target));
        original.setAccountId(null);
        assertFalse(FlashNotePermissionService.isSwitchedAccount(target));
        original.setUserId(null);
        assertFalse(FlashNotePermissionService.isSwitchedAccount(target));
    }

    /** 逐个调用业务写入口，验证只读错误优先于菜单校验和业务副作用。 */
    @Test
    void switchedAccountRejectsEveryWriteEndpoint() {
        var actor = SecurityUserInfo.build(1L, 2L, 99L);
        actor.setOriginalUser(SecurityUserInfo.build(1L, 2L, 3L));
        SecurityUtil.setUser(actor);
        try {
            FlashNoteController controller = new FlashNoteController();
            FlashNotePermissionService permissions = new FlashNotePermissionService();
            ReflectionTestUtils.setField(controller, "permissionService", permissions);
            List<Runnable> writes = List.of(
                    () -> controller.recordPreflight(null, null, null), () -> controller.upload(null, null),
                    () -> controller.importToken(null, null, null), () -> controller.importFile(null),
                    () -> controller.chunk(null, null, null, null, null), () -> controller.relate(null),
                    () -> controller.unrelate(1L, 2L), () -> controller.bindSpeaker(null),
                    () -> controller.regenerate(1L), () -> controller.rename(null), () -> controller.delete(1L),
                    () -> controller.advisorGenerate(1L), () -> controller.saveConfig(null),
                    () -> controller.voiceprintRegister(null, null, null, null),
                    () -> controller.voiceprintRegisterFromSpeaker(null), () -> controller.voiceprintDelete(1L),
                    controller::voiceprintPhrase, () -> controller.registerMyVoiceprint(null, null),
                    controller::deleteMyVoiceprint, () -> permissions.loadEditable(1L), () -> permissions.loadOwned(1L));
            for (Runnable write : writes) {
                assertEquals(FlashNoteErrorCode.SWITCHED_ACCOUNT_READONLY, assertThrows(ServiceException.class, write::run).getResultCode());
            }
        } finally {
            SecurityUtil.clearUser();
        }
    }
}
