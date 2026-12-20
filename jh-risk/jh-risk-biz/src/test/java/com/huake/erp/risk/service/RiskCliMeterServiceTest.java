package com.huake.erp.risk.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.vo.req.RiskCliMeterReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.risk.model.vo.resp.RiskCliMeterRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CLI 风控计量编排（GGXM-7458 RISK-02/RISK-03/RISK-04）。
 *
 * <p>覆盖多令牌同员工频率聚合、冷却到期、账号锁定、临时放行、计数存储失败 fail-closed、
 * 列表跨页去重与越限回滚。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class RiskCliMeterServiceTest {

    private RiskCliMeterService service;

    private RiskCheckService checkService;

    private SimpleUserInfo user;

    @BeforeEach
    void setUp() {
        service = new RiskCliMeterService();
        checkService = mock(RiskCheckService.class);
        ReflectionTestUtils.setField(service, "riskCheckService", checkService);
        ReflectionTestUtils.setField(service, "rateWindowSeconds", 60L);
        ReflectionTestUtils.setField(service, "rateMaxRequests", 3L);
        ReflectionTestUtils.setField(service, "cooldownSeconds", 300L);
        ReflectionTestUtils.setField(service, "listDailyLimit", 0L);

        user = new SimpleUserInfo();
        user.setUserId(9001L);
        user.setTenantId(11L);
        user.setOrgId(22L);
    }

    @Test
    void identityMissingFailsClosed() {
        RiskCliMeterRespVo resp = service.meter(frequency(1), new SimpleUserInfo());
        assertFalse(resp.getAllowed());
        assertEquals("RISK_UNAVAILABLE", resp.getReason());
    }

    @Test
    void userLockBlocksAllMetrics() {
        when(checkService.getCliUserBlockUntil(any())).thenReturn(new Date(System.currentTimeMillis() + 60000L));
        RiskCliMeterRespVo resp = service.meter(frequency(1), user);
        assertFalse(resp.getAllowed());
        assertEquals("BLOCKED", resp.getReason());
        assertTrue(resp.getLockUntil() != null);
    }

    @Test
    void frequencyAggregatesAllTokensOfSameUser() {
        List<String> keys = new ArrayList<>();
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strIncrement(anyString(), anyLong())).thenAnswer(invocation -> {
                keys.add(invocation.getArgument(0));
                return 1L;
            });
            service.meter(frequency(1), user);
            service.meter(frequency(1), user);
        }
        assertEquals(2, keys.size());
        // 同一员工的不同令牌共用同一计数键（Key 只含租户/组织/员工与窗口，不含令牌）
        assertTrue(keys.get(0).contains("9001"));
        assertTrue(keys.get(1).contains("9001"));
    }

    @Test
    void frequencyOverLimitTriggersCooldown() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strIncrement(anyString(), anyLong())).thenReturn(4L);
            RiskCliMeterRespVo resp = service.meter(frequency(1), user);
            assertFalse(resp.getAllowed());
            assertEquals("COOLDOWN", resp.getReason());
            assertEquals(Long.valueOf(300L), resp.getRetryAfterSeconds());
        }
    }

    @Test
    void expiredCooldownIsClearedAndRequestPasses() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGetLong(anyString())).thenReturn(System.currentTimeMillis() - 1000L);
            redis.when(() -> RedisUtil.strIncrement(anyString(), anyLong())).thenReturn(1L);
            RiskCliMeterRespVo resp = service.meter(frequency(1), user);
            assertTrue(resp.getAllowed());
            redis.verify(() -> RedisUtil.delete(anyString()));
        }
    }

    @Test
    void frequencyStorageFailureFailsClosed() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strIncrement(anyString(), anyLong())).thenReturn(null);
            RiskCliMeterRespVo resp = service.meter(frequency(1), user);
            assertFalse(resp.getAllowed());
            assertEquals("RISK_UNAVAILABLE", resp.getReason());
        }
    }

    @Test
    void detailWithoutArchiveKeyIsRejected() {
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);

        RiskCliMeterReqVo req = new RiskCliMeterReqVo();
        req.setMetricType("DETAIL");
        req.setRequestUri("/crm/customer/detail");
        RiskCliMeterRespVo resp = service.meter(req, user);
        assertFalse(resp.getAllowed());
        assertEquals("PARAM_INVALID", resp.getReason());
    }

    @Test
    void temporaryUnlockPassesWithoutCounting() {
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        RiskCheckResultVo unlocked = new RiskCheckResultVo();
        unlocked.setUnlocked(Boolean.TRUE);
        unlocked.setUnlockUntil(new Date(System.currentTimeMillis() + 3600_000L));
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(unlocked);

        RiskCliMeterReqVo req = new RiskCliMeterReqVo();
        req.setMetricType("DETAIL");
        req.setRequestUri("/crm/customer/detail");
        req.setArchiveKey("customer:101");
        RiskCliMeterRespVo resp = service.meter(req, user);
        assertTrue(resp.getAllowed());
        assertEquals(Boolean.TRUE, resp.getUnlocked());
        verify(checkService, never()).countCliArchive(any(), any(), anyString());
    }

    @Test
    void detailCounterFailureFailsClosed() {
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);
        when(checkService.countCliArchive(any(), any(), anyString()))
                .thenThrow(new IllegalStateException("计数存储不可用"));

        RiskCliMeterReqVo req = new RiskCliMeterReqVo();
        req.setMetricType("DETAIL");
        req.setRequestUri("/crm/customer/detail");
        req.setArchiveKey("customer:101");
        RiskCliMeterRespVo resp = service.meter(req, user);
        assertFalse(resp.getAllowed());
        assertEquals("RISK_UNAVAILABLE", resp.getReason());
    }

    @Test
    void listCountsDistinctIdsAcrossPages() {
        ReflectionTestUtils.setField(service, "listDailyLimit", 50L);
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.hashPutIfAbsent(anyString(), anyString(), anyLong())).thenReturn(Boolean.TRUE);
            redis.when(() -> RedisUtil.hashGetSize(anyString())).thenReturn(2L);

            RiskCliMeterReqVo req = new RiskCliMeterReqVo();
            req.setMetricType("LIST");
            req.setRequestUri("/crm/customer/page");
            req.setArchiveIds(List.of("101", "101", "102"));
            RiskCliMeterRespVo resp = service.meter(req, user);

            assertTrue(resp.getAllowed());
            assertEquals(Long.valueOf(2L), resp.getCount());
            redis.verify(() -> RedisUtil.hashPutIfAbsent(anyString(), anyString(), anyLong()), times(2));
        }
    }

    @Test
    void listOverLimitRollsBackNewIds() {
        ReflectionTestUtils.setField(service, "listDailyLimit", 1L);
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);

        // varargs 方法用默认 Answer 按方法名取原始参数，避免 any(Object[].class) 匹配不到（GGXM-7458 D-14）
        List<String> deletedIds = new ArrayList<>();
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class, invocation -> {
            switch (invocation.getMethod().getName()) {
                case "hashPutIfAbsent":
                    return Boolean.TRUE;
                case "hashGetSize":
                    return 2L;
                case "setExpireByKey":
                    return Boolean.TRUE;
                case "hashDelByKeyAndHashKey":
                    Object[] arguments = invocation.getArguments();
                    Object[] keys = arguments.length == 2 && arguments[1] instanceof Object[] values
                            ? values : java.util.Arrays.copyOfRange(arguments, 1, arguments.length);
                    for (Object key : keys) {
                        deletedIds.add(String.valueOf(key));
                    }
                    return (long) keys.length;
                default:
                    return org.mockito.Mockito.RETURNS_DEFAULTS.answer(invocation);
            }
        })) {
            RiskCliMeterReqVo req = new RiskCliMeterReqVo();
            req.setMetricType("LIST");
            req.setRequestUri("/crm/customer/page");
            req.setArchiveIds(List.of("101", "102"));
            RiskCliMeterRespVo resp = service.meter(req, user);

            assertFalse(resp.getAllowed());
            assertEquals("LIST_LIMIT", resp.getReason());
            // 越限批次整批回滚：回滚的正是本次新增的两个档案
            assertEquals(List.of("101", "102"), deletedIds);
        }
    }

    @Test
    void emptyListDoesNotIncreaseCount() {
        ReflectionTestUtils.setField(service, "listDailyLimit", 50L);
        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module());
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.hashGetSize(anyString())).thenReturn(0L);

            RiskCliMeterReqVo req = new RiskCliMeterReqVo();
            req.setMetricType("LIST");
            req.setRequestUri("/crm/customer/page");
            req.setArchiveIds(List.of());
            RiskCliMeterRespVo resp = service.meter(req, user);

            assertTrue(resp.getAllowed());
            redis.verify(() -> RedisUtil.hashPutIfAbsent(anyString(), anyString(), eq(1L)), never());
        }
    }

    private static RiskCliMeterReqVo frequency(int weight) {
        RiskCliMeterReqVo req = new RiskCliMeterReqVo();
        req.setMetricType("FREQUENCY");
        req.setRequestUri("/agent/crm/customer/page");
        req.setWeight(weight);
        return req;
    }

    private static RiskModule module() {
        RiskModule module = new RiskModule();
        module.setModuleId(1100000000000000002L);
        module.setModuleName("客户管理");
        module.setOrgId(22L);
        module.setEnabled(1);
        module.setDefaultLimit(200);
        return module;
    }
}
