package com.huake.erp.risk.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.risk.dao.RiskCaptchaRuleMapper;
import com.huake.erp.risk.dao.RiskCommonMapper;
import com.huake.erp.risk.dao.RiskGlobalTierItemMapper;
import com.huake.erp.risk.dao.RiskGlobalTierMapper;
import com.huake.erp.risk.dao.RiskModuleMapper;
import com.huake.erp.risk.dao.RiskWhitelistRoleMapper;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.entity.RiskWhitelistRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;

/**
 * 风控-新增租户/组织初始化服务
 * <p>新增租户创建组织时由主服务调用（经网关转内部接口），幂等预置：
 * 1. 受控模块种子（8 个模块；客户管理/产品管理限额 200，其余 100）
 * 2. 人机交互滑块验证规则（SLIDER，窗口 30s / 阈值 10 次）
 * 3. 全局梯次基线 + 明细（阈值 100、通知+拦截、跟随全局）
 * 4. 例外白名单（按总经理角色内置，module_id=0 全部模块豁免，角色成员变动自动生效）</p>
 *
 * @author workbuddy
 * @since 2026-09-15
 */
@Slf4j
@Service
public class RiskOrgInitService {

    /**
     * 受控模块种子模板：menuId / 模块名 / 默认限额，与 docs 07 脚本一致
     */
    private static final long[][] MODULE_SEEDS = {
            {1643081585813966850L, 100L}, // 服务商
            {1643081395094769666L, 100L}, // 承运商
            {1643080767392010242L, 100L}, // 供货商
            {1640281163013357570L, 100L}, // 采购订单
            {1640280574317625346L, 100L}, // 出口订单
            {1640280677807882242L, 100L}, // 内销订单
            {5L, 200L},                   // 客户管理
            {2L, 200L},                   // 产品管理
    };
    private static final String[] MODULE_NAMES = {
            "服务商", "承运商", "供货商", "采购订单",
            "出口订单", "内销订单", "客户管理", "产品管理",
    };

    /**
     * 滑块验证规则参数：窗口期(秒) / 触发阈值(次)，与线上统一稿一致（窗口期30秒/阈值10次）
     */
    private static final int SLIDER_WINDOW_SECONDS = 30;
    private static final int SLIDER_THRESHOLD_COUNT = 10;
    private static final String SLIDER_CHALLENGE_TYPE = "SLIDER";

    /**
     * 梯次基线参数
     */
    private static final int TIER_BASE_LIMIT = 100;
    private static final String TIER_NOTIFY_CHANNELS = "STATION,EMAIL";
    private static final String TIER_UNLOCK_POLICY = "DAWN";
    private static final int TIER_FORCE_UNLOCK_HOURS = 2;

    /**
     * 梯次明细参数
     */
    private static final String TIER_ITEM_NAME = "通知相关人员";
    private static final String TIER_ITEM_TRIGGER_TYPE = "PERCENT";
    private static final int TIER_ITEM_TRIGGER_VALUE = 100;
    private static final String TIER_ITEM_HANDLE_TYPE = "NOTIFY_BLOCK";
    private static final String TIER_ITEM_LOCK_POLICY = "FOLLOW_GLOBAL";

    @Resource
    private RiskModuleMapper riskModuleMapper;

    @Resource
    private RiskCaptchaRuleMapper riskCaptchaRuleMapper;

    @Resource
    private RiskGlobalTierMapper riskGlobalTierMapper;

    @Resource
    private RiskGlobalTierItemMapper riskGlobalTierItemMapper;

    @Resource
    private RiskWhitelistRoleMapper riskWhitelistRoleMapper;

    @Resource
    private RiskCommonMapper riskCommonMapper;

    /**
     * 组织风控初始化（幂等：已存在则跳过）
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param gmRoleId 该组织「总经理」角色ID（可为空，缺省时按角色名兜底查询）
     * @return 初始化总条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int initOrg(Long orgId, Long tenantId, Long gmRoleId) {
        if (Objects.isNull(orgId)) {
            log.warn("风控组织初始化跳过：orgId 为空");
            return 0;
        }
        int total = initModules(orgId, tenantId);
        total += initGlobalTier(orgId, tenantId);
        total += initGmRoleWhitelist(orgId, tenantId, gmRoleId);
        log.info("风控组织初始化完成，orgId={}, tenantId={}, 共预置 {} 条", orgId, tenantId, total);
        return total;
    }

    /**
     * 受控模块种子 + 对应滑块验证规则（幂等）
     */
    private int initModules(Long orgId, Long tenantId) {
        int total = 0;
        for (int i = 0; i < MODULE_SEEDS.length; i++) {
            Long menuId = MODULE_SEEDS[i][0];
            Integer moduleLimit = (int) MODULE_SEEDS[i][1];
            Long moduleId = insertModuleIfAbsent(orgId, tenantId, menuId, MODULE_NAMES[i], moduleLimit);
            if (Objects.nonNull(moduleId) && insertCaptchaIfAbsent(orgId, tenantId, moduleId)) {
                total++;
            }
        }
        return total;
    }

    /**
     * 插入受控模块（幂等：同组织同菜单已存在则跳过）
     *
     * @return 模块ID；已存在返回已有模块ID
     */
    private Long insertModuleIfAbsent(Long orgId, Long tenantId, Long menuId, String moduleName, Integer defaultLimit) {
        RiskModule exist = riskModuleMapper.selectOne(new LambdaQueryWrapper<RiskModule>()
                .eq(RiskModule::getTenantId, tenantId)
                .eq(RiskModule::getOrgId, orgId)
                .eq(RiskModule::getMenuId, menuId)
                .eq(RiskModule::getDeleteFlag, 0)
                .last("limit 1"));
        if (Objects.nonNull(exist)) {
            return exist.getModuleId();
        }
        RiskModule module = new RiskModule();
        module.setModuleId(IdWorker.getId());
        module.setMenuId(menuId);
        module.setModuleName(moduleName);
        module.setDefaultLimit(defaultLimit);
        module.setEnabled(1);
        module.setForceMonitor(0);
        module.setRemarks("受控模块（系统预制）");
        module.setOrgId(orgId);
        module.setTenantId(tenantId);
        module.setDeleteFlag(0);
        module.setCreateBy(CommonConstants.SYSTEM_BY);
        module.setCreateTime(new Date());
        riskModuleMapper.insert(module);
        return module.getModuleId();
    }

    /**
     * 插入滑块验证规则（幂等：同组织同模块已存在则跳过）
     *
     * @return true-本次新增
     */
    private boolean insertCaptchaIfAbsent(Long orgId, Long tenantId, Long moduleId) {
        RiskCaptchaRule exist = riskCaptchaRuleMapper.selectOne(new LambdaQueryWrapper<RiskCaptchaRule>()
                .eq(RiskCaptchaRule::getTenantId, tenantId)
                .eq(RiskCaptchaRule::getOrgId, orgId)
                .eq(RiskCaptchaRule::getModuleId, moduleId)
                .eq(RiskCaptchaRule::getDeleteFlag, 0)
                .last("limit 1"));
        if (Objects.nonNull(exist)) {
            return false;
        }
        RiskCaptchaRule rule = new RiskCaptchaRule();
        rule.setRuleId(IdWorker.getId());
        rule.setModuleId(moduleId);
        rule.setWindowSeconds(SLIDER_WINDOW_SECONDS);
        rule.setThresholdCount(SLIDER_THRESHOLD_COUNT);
        rule.setChallengeType(SLIDER_CHALLENGE_TYPE);
        rule.setEnabled(1);
        rule.setRemarks("滑块验证（系统预置：窗口期30秒/阈值10次）");
        rule.setOrgId(orgId);
        rule.setTenantId(tenantId);
        rule.setDeleteFlag(0);
        rule.setCreateBy(CommonConstants.SYSTEM_BY);
        rule.setCreateTime(new Date());
        riskCaptchaRuleMapper.insert(rule);
        return true;
    }

    /**
     * 全局梯次基线 + 明细（幂等：租户+组织单例）
     *
     * @return 本次新增条数（基线 1 + 明细 1）
     */
    private int initGlobalTier(Long orgId, Long tenantId) {
        RiskGlobalTier exist = riskGlobalTierMapper.selectOne(new LambdaQueryWrapper<RiskGlobalTier>()
                .eq(RiskGlobalTier::getTenantId, tenantId)
                .eq(RiskGlobalTier::getOrgId, orgId)
                .eq(RiskGlobalTier::getDeleteFlag, 0)
                .last("limit 1"));
        if (Objects.nonNull(exist)) {
            return 0;
        }
        RiskGlobalTier tier = new RiskGlobalTier();
        tier.setTierId(IdWorker.getId());
        tier.setBaseLimit(TIER_BASE_LIMIT);
        tier.setNotifyChannels(TIER_NOTIFY_CHANNELS);
        tier.setUnlockPolicy(TIER_UNLOCK_POLICY);
        tier.setForceUnlockHours(TIER_FORCE_UNLOCK_HOURS);
        tier.setEnabled(1);
        tier.setOrgId(orgId);
        tier.setTenantId(tenantId);
        tier.setDeleteFlag(0);
        tier.setCreateBy(CommonConstants.SYSTEM_BY);
        tier.setCreateTime(new Date());
        riskGlobalTierMapper.insert(tier);

        RiskGlobalTierItem item = new RiskGlobalTierItem();
        item.setItemId(IdWorker.getId());
        item.setTierId(tier.getTierId());
        item.setTierName(TIER_ITEM_NAME);
        item.setTriggerType(TIER_ITEM_TRIGGER_TYPE);
        item.setTriggerValue(TIER_ITEM_TRIGGER_VALUE);
        item.setHandleType(TIER_ITEM_HANDLE_TYPE);
        item.setLockPolicy(TIER_ITEM_LOCK_POLICY);
        item.setLockHours(null);
        // 空接收人 = 默认通知组织总经理
        item.setReceiverIds("");
        item.setSortNo(1);
        item.setEnabled(1);
        item.setOrgId(orgId);
        item.setTenantId(tenantId);
        item.setDeleteFlag(0);
        item.setCreateBy(CommonConstants.SYSTEM_BY);
        item.setCreateTime(new Date());
        riskGlobalTierItemMapper.insert(item);
        return 2;
    }

    /**
     * 角色维度白名单（幂等：总经理角色 + 全部模块已存在则跳过）
     *
     * @param gmRoleId 总经理角色ID，为空时按角色名兜底查询
     * @return 本次新增条数 0/1
     */
    private int initGmRoleWhitelist(Long orgId, Long tenantId, Long gmRoleId) {
        if (Objects.isNull(gmRoleId)) {
            gmRoleId = riskCommonMapper.selectGmRoleIdByOrgId(orgId);
        }
        if (Objects.isNull(gmRoleId)) {
            log.warn("风控组织初始化跳过角色白名单：组织 {} 无总经理角色", orgId);
            return 0;
        }
        RiskWhitelistRole exist = riskWhitelistRoleMapper.selectOne(new LambdaQueryWrapper<RiskWhitelistRole>()
                .eq(RiskWhitelistRole::getTenantId, tenantId)
                .eq(RiskWhitelistRole::getOrgId, orgId)
                .eq(RiskWhitelistRole::getRoleId, gmRoleId)
                .eq(RiskWhitelistRole::getModuleId, RiskWhitelistService.ALL_MODULE)
                .eq(RiskWhitelistRole::getDeleteFlag, 0)
                .last("limit 1"));
        if (Objects.nonNull(exist)) {
            return 0;
        }
        RiskWhitelistRole roleWhitelist = new RiskWhitelistRole();
        roleWhitelist.setWhitelistId(IdWorker.getId());
        roleWhitelist.setRoleId(gmRoleId);
        roleWhitelist.setModuleId(RiskWhitelistService.ALL_MODULE);
        roleWhitelist.setStatus(1);
        roleWhitelist.setRemarks(RiskWhitelistService.GM_DEFAULT_REMARKS);
        roleWhitelist.setOrgId(orgId);
        roleWhitelist.setTenantId(tenantId);
        roleWhitelist.setDeleteFlag(0);
        roleWhitelist.setCreateBy(CommonConstants.SYSTEM_BY);
        roleWhitelist.setCreateTime(new Date());
        riskWhitelistRoleMapper.insert(roleWhitelist);
        return 1;
    }

}