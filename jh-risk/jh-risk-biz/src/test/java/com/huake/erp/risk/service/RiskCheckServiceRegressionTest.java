package com.huake.erp.risk.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 联调缺陷回归（GGXM-7458 D-11/D-12）。
 *
 * <p>D-11：重复访问同一档案时计数必须从 Redis 读出当前值，不能因 Jackson 反序列化失败回落数据库得到 0；
 * D-12：CLI 列表实际路径 {@code /crm/customer/page} 需通过别名规则解析到受控模块。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class RiskCheckServiceRegressionTest {

    private RiskCheckService service;

    private RiskModuleService riskModuleService;

    private RiskLimitOverrideService riskLimitOverrideService;

    private RiskGlobalTierService riskGlobalTierService;

    private SimpleUserInfo user;

    private RiskModule module;

    @BeforeEach
    void setUp() {
        service = new RiskCheckService();
        riskModuleService = mock(RiskModuleService.class);
        riskLimitOverrideService = mock(RiskLimitOverrideService.class);
        riskGlobalTierService = mock(RiskGlobalTierService.class);
        ReflectionTestUtils.setField(service, "riskModuleService", riskModuleService);
        ReflectionTestUtils.setField(service, "riskLimitOverrideService", riskLimitOverrideService);
        ReflectionTestUtils.setField(service, "riskGlobalTierService", riskGlobalTierService);
        ReflectionTestUtils.setField(service, "riskBrowseStatMapper", mock(RiskBrowseStatMapper.class));
        ReflectionTestUtils.setField(service, "cliPathAliasConfig", "/crm/customer=/crm/custom/base");

        user = new SimpleUserInfo();
        user.setUserId(9001L);
        user.setTenantId(11L);
        user.setOrgId(22L);

        module = new RiskModule();
        module.setModuleId(501L);
        module.setModuleName("客户档案");
        module.setOrgId(22L);
        module.setEnabled(1);
        module.setDefaultLimit(5);
        module.setMenuDepth(1);
        // 仅按菜单前缀匹配，模拟未配置明细路径的客户模块
        module.setMenuPath("/crm/custom/base/**");
        module.setDetailPaths(null);
    }

    /**
     * D-11：重复访问已去重档案时，返回 Redis 中的当前计数与剩余额度，而不是 0。
     */
    @Test
    void repeatedArchiveVisitReturnsCurrentCountAndRemain() {
        when(riskLimitOverrideService.selectEffectiveLimit(anyLong(), anyLong())).thenReturn(5);
        when(riskGlobalTierService.loadEnabledTier()).thenReturn(null);
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            // 档案当日已访问过（网页或 CLI 任一端），不再自增
            redis.when(() -> RedisUtil.hashPutIfAbsent(anyString(), anyString(), any()))
                    .thenReturn(Boolean.FALSE);
            // 计数由 INCR 写入纯数字，读取必须走 Long 通道
            redis.when(() -> RedisUtil.strGetLong(anyString())).thenReturn(3L);

            RiskCheckResultVo result = service.countCliArchive(user, module, "customer:1001");

            assertEquals(Integer.valueOf(3), result.getBrowseCount());
            assertEquals(Integer.valueOf(5), result.getEffectiveLimit());
            assertEquals(Integer.valueOf(2), result.getRemainCount());
        }
    }

    /**
     * D-11：首次访问仍按 INCR 返回值计数，且写库路径不被误触发。
     */
    @Test
    void firstArchiveVisitUsesIncrementResult() {
        when(riskLimitOverrideService.selectEffectiveLimit(anyLong(), anyLong())).thenReturn(5);
        when(riskGlobalTierService.loadEnabledTier()).thenReturn(null);
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.hashPutIfAbsent(anyString(), anyString(), any()))
                    .thenReturn(Boolean.TRUE);
            redis.when(() -> RedisUtil.strIncrement(anyString())).thenReturn(1L);

            RiskCheckResultVo result = service.countCliArchive(user, module, "customer:1002");

            assertEquals(Integer.valueOf(1), result.getBrowseCount());
            assertEquals(Integer.valueOf(4), result.getRemainCount());
        }
    }

    /**
     * D-12：CLI 列表实际路径经别名解析后纳入受控模块，不再 monitored=false。
     */
    @Test
    void cliCustomerListPathResolvesViaAlias() {
        when(riskModuleService.listMonitoredModules()).thenReturn(Collections.singletonList(module));

        RiskModule byAlias = service.resolveCliModule(null, "/crm/customer/page", user);
        assertNotNull(byAlias, "CLI 客户列表路径应解析到受控模块");
        assertEquals(Long.valueOf(501L), byAlias.getModuleId());

        RiskModule byWebPath = service.resolveCliModule(null, "/crm/custom/base/page", user);
        assertNotNull(byWebPath);
        assertEquals(Long.valueOf(501L), byWebPath.getModuleId());
    }

    /**
     * D-12：别名按路径边界匹配，不能把 /crm/customerXxx 误判为客户模块。
     */
    @Test
    void cliPathAliasRespectsPathBoundary() {
        when(riskModuleService.listMonitoredModules()).thenReturn(Collections.singletonList(module));

        assertNull(service.resolveCliModule(null, "/crm/customerX/page", user));
    }
}
