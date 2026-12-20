package com.huake.erp.risk.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.vo.req.RiskCliMeterReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCliMeterRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * CLI 列表每日不同档案额度回归（GGXM-7458 RQ-13）。
 *
 * <p>口径：每日不同档案额度=100，从第 1 页连续取，第 101 个新档案必须返回 LIST_LIMIT 并回滚本次新增，
 * 不返回新增名录；空列表不计数。额度仍由 {@code risk.cli.list.default-daily-limit} 控制，测试环境配 100。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class RiskCliListQuotaTest {

    private RiskCliMeterService service;

    private RiskCheckService checkService;

    private SimpleUserInfo user;

    private RiskModule module;

    @BeforeEach
    void setUp() {
        service = new RiskCliMeterService();
        checkService = mock(RiskCheckService.class);
        ReflectionTestUtils.setField(service, "riskCheckService", checkService);
        ReflectionTestUtils.setField(service, "listDailyLimit", 100L);

        user = new SimpleUserInfo();
        user.setUserId(9041L);
        user.setTenantId(11L);
        user.setOrgId(22L);

        module = new RiskModule();
        module.setModuleId(601L);
        module.setModuleName("供货商档案");

        when(checkService.getCliUserBlockUntil(any())).thenReturn(null);
        when(checkService.resolveCliModule(any(), anyString(), any())).thenReturn(module);
        when(checkService.checkCliModuleAccess(any(), any())).thenReturn(null);
    }

    /**
     * 第 1 页 50 条、第 2 页 50 条正常放行；第 3 页 24 条全部为新档案，累计 124 > 100，整批回滚并拦截。
     */
    @Test
    void thirdPageOfNewArchivesIsRejectedAndRolledBack() {
        Set<String> stored = new HashSet<>();
        try (MockedStatic<RedisUtil> redis = mockRedis(stored)) {

            RiskCliMeterRespVo first = service.meter(list(page(1, 50)), user);
            assertTrue(first.getAllowed());
            assertEquals(Long.valueOf(50L), first.getCount());
            assertEquals(Long.valueOf(50L), first.getRemain());

            RiskCliMeterRespVo second = service.meter(list(page(51, 50)), user);
            assertTrue(second.getAllowed());
            assertEquals(Long.valueOf(100L), second.getCount());
            assertEquals(Long.valueOf(0L), second.getRemain());

            RiskCliMeterRespVo third = service.meter(list(page(101, 24)), user);
            assertFalse(third.getAllowed(), "第 101 个新档案必须被拦截");
            assertEquals("LIST_LIMIT", third.getReason());
            assertEquals(Long.valueOf(100L), third.getCount());
            assertEquals(Long.valueOf(100L), third.getLimit());
            assertEquals(Long.valueOf(0L), third.getRemain());

            assertEquals(100, stored.size(), "越限批次必须整批回滚，已计数档案保持 100");
            assertFalse(stored.contains("S101"));
            assertFalse(stored.contains("S124"));
        }
    }

    /**
     * 空列表不增加计数。
     */
    @Test
    void emptyListDoesNotIncreaseCount() {
        Set<String> stored = new HashSet<>();
        try (MockedStatic<RedisUtil> redis = mockRedis(stored)) {
            service.meter(list(page(1, 100)), user);

            RiskCliMeterRespVo empty = service.meter(list(new ArrayList<>()), user);

            assertTrue(empty.getAllowed());
            assertEquals(Long.valueOf(100L), empty.getCount());
            assertEquals(Long.valueOf(0L), empty.getRemain());
            assertEquals(100, stored.size());
        }
    }

    /**
     * 第 101 个新档案单独请求时同样拦截，且不写入该档案。
     */
    @Test
    void singleNewArchiveOverLimitIsRejected() {
        Set<String> stored = new HashSet<>();
        try (MockedStatic<RedisUtil> redis = mockRedis(stored)) {
            service.meter(list(page(1, 100)), user);

            RiskCliMeterRespVo over = service.meter(list(page(101, 1)), user);

            assertFalse(over.getAllowed());
            assertEquals("LIST_LIMIT", over.getReason());
            assertEquals(100, stored.size());
            assertFalse(stored.contains("S101"));
        }
    }

    /**
     * 用默认 Answer 模拟 RedisUtil：varargs 方法不做 matcher 匹配（Mockito 对 varargs 展开方式不稳定，
     * 用 any(Object[].class) 会导致桩不生效、回滚未执行），直接按方法名取原始参数，规避匹配问题（GGXM-7458 D-14）。
     *
     * @param stored 模拟的当日已计数档案集合
     * @return 静态 mock 句柄
     */
    private MockedStatic<RedisUtil> mockRedis(Set<String> stored) {
        return mockStatic(RedisUtil.class, invocation -> {
            switch (invocation.getMethod().getName()) {
                case "hashGetSize":
                    return (long) stored.size();
                case "hashPutIfAbsent":
                    // getArgument 是泛型方法，直接内联会推断成 String.valueOf(char[]) 而抛 ClassCastException
                    Object hashKey = invocation.getArgument(1);
                    stored.add(String.valueOf(hashKey));
                    return Boolean.TRUE;
                case "setExpireByKey":
                    return Boolean.TRUE;
                case "hashDelByKeyAndHashKey":
                    String[] keys = archiveKeys(invocation.getArguments());
                    for (String key : keys) {
                        stored.remove(key);
                    }
                    return (long) keys.length;
                default:
                    return RETURNS_DEFAULTS.answer(invocation);
            }
        });
    }

    /**
     * 兼容 Mockito 对 varargs 的两种参数形态：整体作为 Object[] 传入，或展开为多个参数。
     *
     * @param arguments 调用参数
     * @return 待删除的 hash key
     */
    private static String[] archiveKeys(Object[] arguments) {
        if (arguments.length == 2 && arguments[1] instanceof Object[] values) {
            String[] result = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                result[i] = String.valueOf(values[i]);
            }
            return result;
        }
        String[] result = new String[Math.max(arguments.length - 1, 0)];
        for (int i = 1; i < arguments.length; i++) {
            result[i - 1] = String.valueOf(arguments[i]);
        }
        return result;
    }

    private RiskCliMeterReqVo list(List<String> archiveIds) {
        RiskCliMeterReqVo req = new RiskCliMeterReqVo();
        req.setMetricType("LIST");
        req.setRequestUri("/bp/supplier/page");
        req.setArchiveIds(archiveIds);
        return req;
    }

    private List<String> page(int from, int size) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ids.add(String.format("S%03d", from + i));
        }
        return ids;
    }
}
