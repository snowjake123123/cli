package com.huake.erp.follower.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.dao.FollowerConfigMapper;
import com.huake.erp.follower.entity.FollowerConfig;
import com.huake.erp.follower.entity.FollowerConfigLog;
import com.huake.erp.follower.entity.FollowerConfigUser;
import com.huake.erp.follower.entity.FollowerDirectRule;
import com.huake.erp.follower.enums.FollowerAllocationRuleTypeEnum;
import com.huake.erp.follower.enums.FollowerErrorCode;
import com.huake.erp.follower.enums.FollowerOrderTypeEnum;
import com.huake.erp.follower.enums.FollowerScopeEnum;
import com.huake.erp.follower.vo.req.FollowerCheckReqVo;
import com.huake.erp.follower.vo.req.FollowerConfigSaveReqVo;
import com.huake.erp.follower.vo.resp.FollowerCheckRespVo;
import com.huake.erp.follower.vo.resp.FollowerConfigRespVo;
import com.huake.erp.follower.vo.resp.FollowerScopeOptionRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 跟单配置服务
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerConfigService extends ServiceImpl<FollowerConfigMapper, FollowerConfig> {

    @Resource
    private FollowerConfigUserService followerConfigUserService;

    @Resource
    private FollowerDirectRuleService followerDirectRuleService;

    @Resource
    private FollowerConfigLogService followerConfigLogService;

    @Resource
    private FollowerUserService followerUserService;

    @Resource
    private FollowerPermissionService followerPermissionService;
    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private SysUserService sysUserService;

    public static final Integer DOMESTIC_FOLLOWER_TYPE = FollowerOrderTypeEnum.DOMESTIC_FOLLOWER.getCode();
    public static final Integer EXPORT_FOLLOWER_TYPE = FollowerOrderTypeEnum.EXPORT_FOLLOWER.getCode();

    /**
     * 获取当前组织的跟单配置（兼容旧调用，默认返回内销配置）
     *
     * @return 配置详情
     */
    public BaseResult<FollowerConfigRespVo> getConfig() {
        return getFollowerConfigByOrderType(DOMESTIC_FOLLOWER_TYPE);
    }

    /**
     * 根据订单类型获取跟单配置
     *
     * @param orderType 订单类型：1-内销，2-出口
     * @return 配置详情
     */
    public BaseResult<FollowerConfigRespVo> getFollowerConfigByOrderType(Integer orderType) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FollowerConfig config = getBaseMapper().selectByOrgIdAndOrderType(user.getOrgId(), user.getTenantId(), orderType);

        // 如果没有配置，初始化默认配置
        if (config == null) {
            config = initDefaultConfig(user, orderType);
        }

        FollowerConfigRespVo respVo = convertToRespVo(config, user);
        respVo.setOrderType(orderType);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 从外销跟单配置同步到内销跟单配置（4.1.7）
     * 将出口订单的跟单人员清单、分配规则、定向规则覆盖到内销配置
     *
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> syncConfigFromExportToDomestic() {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 获取出口配置
        FollowerConfig exportConfig = getBaseMapper().selectByOrgIdAndOrderType(user.getOrgId(), user.getTenantId(), EXPORT_FOLLOWER_TYPE);
        if (exportConfig == null) {
            exportConfig = initDefaultConfig(user, EXPORT_FOLLOWER_TYPE);
        }

        // 获取内销配置
        FollowerConfig domesticConfig = getBaseMapper().selectByOrgIdAndOrderType(user.getOrgId(), user.getTenantId(), DOMESTIC_FOLLOWER_TYPE);
        if (domesticConfig == null) {
            domesticConfig = initDefaultConfig(user, DOMESTIC_FOLLOWER_TYPE);
        }

        // 复制出口配置的跟单相关设置到内销配置（保留开关、范围等独立设置）
        domesticConfig.setConfigSwitch(exportConfig.getConfigSwitch());
        domesticConfig.setSupplyChainScopes(exportConfig.getSupplyChainScopes());
        domesticConfig.setLogisticsScopes(exportConfig.getLogisticsScopes());
        domesticConfig.setViewArchivePermission(exportConfig.getViewArchivePermission());
        domesticConfig.setSelectAllArchive(exportConfig.getSelectAllArchive());
        domesticConfig.setManagerUserId(exportConfig.getManagerUserId());
        domesticConfig.setManagerUserEnabled(exportConfig.getManagerUserEnabled());
        domesticConfig.setRepurchaseRule(exportConfig.getRepurchaseRule());
        domesticConfig.setInquirySupportRule(exportConfig.getInquirySupportRule());
        domesticConfig.setSourceOrderAllocationRule(exportConfig.getSourceOrderAllocationRule());
        domesticConfig.setDistributionRule(exportConfig.getDistributionRule());
        domesticConfig.setSalesAllocationRule(exportConfig.getSalesAllocationRule());

        domesticConfig.setAllocationRuleType(exportConfig.getAllocationRuleType());
        domesticConfig.setUpdateBy(user.getUserId());
        domesticConfig.setUpdateTime(new Date());
        updateById(domesticConfig);

        // 同步跟单人员清单
        List<FollowerConfigUser> exportUsers = followerConfigUserService.getUsersByConfigId(exportConfig.getId());
        followerConfigUserService.saveUsers(domesticConfig.getId(),
                exportUsers.stream().map(FollowerConfigUser::getUserId).collect(Collectors.toList()), user);

        // 同步定向分配规则
        followerDirectRuleService.deleteByConfigId(domesticConfig.getId());
        List<FollowerDirectRule> exportRules = followerDirectRuleService.getRulesByConfigId(exportConfig.getId());
        if (CollUtil.isNotEmpty(exportRules)) {
            for (FollowerDirectRule exportRule : exportRules) {
                FollowerDirectRule domesticRule = new FollowerDirectRule();
                domesticRule.setConfigId(domesticConfig.getId());
                domesticRule.setPriority(exportRule.getPriority());
                domesticRule.setTargetType(exportRule.getTargetType());
                domesticRule.setTargetIds(exportRule.getTargetIds());
                domesticRule.setFollowerIds(exportRule.getFollowerIds());
                domesticRule.setOrgId(user.getOrgId());
                domesticRule.setTenantId(user.getTenantId());
                domesticRule.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                domesticRule.setCreateBy(user.getUserId());
                domesticRule.setCreateTime(new Date());
                domesticRule.setUpdateBy(user.getUserId());
                domesticRule.setUpdateTime(new Date());
                followerDirectRuleService.save(domesticRule);
            }
        }

        // 记录变更日志
        followerConfigLogService.saveLog(domesticConfig, domesticConfig, user);

        // 删除缓存
        String realKey = RedisDataKeyEnum.FOLLOWER_CONFIG.getRealKey(user.getTenantId(),
                user.getOrgId(), domesticConfig.getOrderType());
        RedisUtil.delete(realKey);

        log.info("外销跟单配置已同步到内销配置 orgId={}", user.getOrgId());
        return BaseResult.ofSuccess();
    }

    private static boolean isABoolean(Integer targetBillType, FollowerConfig config) {
        if (config.getConfigSwitch() == null || config.getConfigSwitch() == 0) {
            return false;
        }

        String supplyChainScopes = config.getSupplyChainScopes();
        if (CharSequenceUtil.isNotBlank(supplyChainScopes)
                && Arrays.asList(supplyChainScopes.split(StrPool.COMMA)).contains(targetBillType.toString())) {
            return true;
        }
        String logisticsScopes = config.getLogisticsScopes();
        if (CharSequenceUtil.isNotBlank(logisticsScopes)
                && Arrays.asList(logisticsScopes.split(StrPool.COMMA)).contains(targetBillType.toString())) {
            return true;
        }
        return false;
    }

    /**
     * 获取跟单范围选项
     *
     * @param orderType 订单类型：1-内销，2-出口
     * @return 选项列表
     */
    public BaseResult<FollowerScopeOptionRespVo> getScopeOptions(Integer orderType) {
        FollowerScopeOptionRespVo respVo = new FollowerScopeOptionRespVo();
        Locale locale = UserLocaleContextHolder.getLocale();
        // 供应链选项
        List<FollowerScopeOptionRespVo.ScopeOptionVo> supplyChainOptions = FollowerScopeEnum.getSupplyChainScopes()
                .stream()
                .map(e -> {
                    FollowerScopeOptionRespVo.ScopeOptionVo vo = new FollowerScopeOptionRespVo.ScopeOptionVo();
                    vo.setCode(e.getCode());
                    vo.setBillType(e.getBillTypeEnum().getValue());
                    vo.setName(i18nConverter.convertConstant(e.getI18nKey(), locale));
                    vo.setI18nKey(e.getI18nKey());
                    vo.setDefaultSelected(true);
                    return vo;
                })
                .collect(Collectors.toList());

        // 物流报关选项（根据订单类型过滤，内销时去掉报关单证）
        List<FollowerScopeOptionRespVo.ScopeOptionVo> logisticsOptions = FollowerScopeEnum.getLogisticsScopesForOrderType(orderType)
                .stream()
                .map(e -> {
                    FollowerScopeOptionRespVo.ScopeOptionVo vo = new FollowerScopeOptionRespVo.ScopeOptionVo();
                    vo.setCode(e.getCode());
                    vo.setBillType(e.getBillTypeEnum().getValue());
                    vo.setName(i18nConverter.convertConstant(e.getI18nKey(), locale));
                    vo.setI18nKey(e.getI18nKey());
                    vo.setDefaultSelected(true);
                    return vo;
                })
                .collect(Collectors.toList());

        respVo.setSupplyChainOptions(supplyChainOptions);
        respVo.setLogisticsOptions(logisticsOptions);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 校验保存请求
     *
     * @param reqVo 请求参数
     * @return 校验结果
     */
    private BaseResult<Object> validateSaveReq(FollowerConfigSaveReqVo reqVo) {
        // 校验分配规则类型
        if (!FollowerAllocationRuleTypeEnum.isValid(reqVo.getAllocationRuleType())) {
            return BaseResult.ofFail(FollowerErrorCode.INVALID_ALLOCATION_RULE_TYPE);
        }

        // 校验跟单范围 - 至少勾选一项
        boolean hasSupplyScope = CollUtil.isNotEmpty(reqVo.getSupplyChainScopes());
        boolean hasLogisticsScope = CollUtil.isNotEmpty(reqVo.getLogisticsScopes());
        if (!hasSupplyScope && !hasLogisticsScope) {
            return BaseResult.ofFail(FollowerErrorCode.SCOPE_EMPTY);
        }

        // 校验跟单人员数量
        if (CollUtil.isEmpty(reqVo.getFollowerUserIds())) {
            return BaseResult.ofFail(FollowerErrorCode.FOLLOWER_USER_EMPTY);
        }
        if (reqVo.getFollowerUserIds().size() > 50) {
            return BaseResult.ofFail(FollowerErrorCode.FOLLOWER_USER_LIMIT_EXCEEDED);
        }

        // 校验跟单人员中启用的用户不能为空
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> enabledUserIds = reqVo.getFollowerUserIds().stream()
                .filter(userId -> !followerUserService.isUserDisabled(userId, user.getOrgId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(enabledUserIds)) {
            return BaseResult.ofFail(FollowerErrorCode.FOLLOWER_USER_EMPTY);
        }

        // 校验定向分配规则
        if (FollowerAllocationRuleTypeEnum.DIRECT.getCode().equals(reqVo.getAllocationRuleType())
                && CollUtil.isNotEmpty(reqVo.getDirectRules())) {
            for (FollowerConfigSaveReqVo.FollowerDirectRuleReqVo rule : reqVo.getDirectRules()) {
                // 校验被分配对象
                if (CollUtil.isEmpty(rule.getTargetIds())) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_TARGET_EMPTY);
                }
                // 校验被分配对象中启用对象不能为空
                List<Long> enabledTargetIds;
                if (rule.getTargetType() == 1) {
                    enabledTargetIds = rule.getTargetIds().stream()
                            .filter(id -> !followerUserService.isUserDisabled(id, user.getOrgId()))
                            .collect(Collectors.toList());
                } else {
                    enabledTargetIds = rule.getTargetIds().stream()
                            .filter(id -> !followerUserService.isDeptDisabled(id, user.getOrgId()))
                            .collect(Collectors.toList());
                }
                if (CollUtil.isEmpty(enabledTargetIds)) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_TARGET_EMPTY);
                }

                if (rule.getTargetIds().size() > 50) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_TARGET_LIMIT_EXCEEDED);
                }
                // 校验跟单员
                if (CollUtil.isEmpty(rule.getFollowerIds())) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_FOLLOWER_EMPTY);
                }
                // 校验跟单员中启用的用户不能为空
                List<Long> enabledFollowerIds = rule.getFollowerIds().stream()
                        .filter(id -> !followerUserService.isUserDisabled(id, user.getOrgId()))
                        .collect(Collectors.toList());
                if (CollUtil.isEmpty(enabledFollowerIds)) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_FOLLOWER_EMPTY);
                }
                if (rule.getFollowerIds().size() > 20) {
                    return BaseResult.ofFail(FollowerErrorCode.DIRECT_RULE_FOLLOWER_LIMIT_EXCEEDED);
                }
            }
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 预校验配置(检查禁用人员)
     *
     * @param reqVo 请求参数
     * @return 校验结果
     */
    public BaseResult<FollowerCheckRespVo> checkConfig(FollowerCheckReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FollowerCheckRespVo respVo = new FollowerCheckRespVo();
        respVo.setHasDisabled(false);

        // 0. 检查管理人员禁用状态
        if (reqVo.getManagerUserId() != null) {
            Map<Long, FollowerCheckRespVo.DisabledInfoVo> disabledManagerMap = followerUserService
                    .getDisabledUsers(Collections.singletonList(reqVo.getManagerUserId()), user.getOrgId());
            if (CollUtil.isNotEmpty(disabledManagerMap)) {
                respVo.setHasDisabled(true);
                respVo.setDisabledManager(disabledManagerMap.get(reqVo.getManagerUserId()));
            }
        }

        // 1. 检查跟单人员禁用状态
        if (CollUtil.isNotEmpty(reqVo.getFollowerUserIds())) {
            Map<Long, FollowerCheckRespVo.DisabledInfoVo> disabledUsers = followerUserService
                    .getDisabledUsers(reqVo.getFollowerUserIds(), user.getOrgId());
            if (CollUtil.isNotEmpty(disabledUsers)) {
                respVo.setHasDisabled(true);
                respVo.setDisabledFollowerUsers(new ArrayList<>(disabledUsers.values()));
            }
        }

        // 2. 检查定向规则中的禁用对象
        if (CollUtil.isNotEmpty(reqVo.getDirectRules())) {
            List<FollowerCheckRespVo.RuleDisabledInfoVo> ruleDisabledList = new ArrayList<>();
            int index = 1;
            for (FollowerCheckReqVo.DirectRuleCheckVo rule : reqVo.getDirectRules()) {
                FollowerCheckRespVo.RuleDisabledInfoVo ruleDisabled = new FollowerCheckRespVo.RuleDisabledInfoVo();
                ruleDisabled.setRuleIndex(index);
                boolean hasDisabledInRule = false;

                // 检查被分配对象
                if (CollUtil.isNotEmpty(rule.getTargetIds())) {
                    Map<Long, FollowerCheckRespVo.DisabledInfoVo> disabledTargets;
                    if (rule.getTargetType() == 1) {
                        disabledTargets = followerUserService.getDisabledUsers(rule.getTargetIds(), user.getOrgId());
                    } else {
                        disabledTargets = followerUserService.getDisabledDepts(rule.getTargetIds(), user.getOrgId());
                    }
                    if (CollUtil.isNotEmpty(disabledTargets)) {
                        hasDisabledInRule = true;
                        ruleDisabled.setDisabledTargets(new ArrayList<>(disabledTargets.values()));
                    }
                }

                // 检查跟单员
                if (CollUtil.isNotEmpty(rule.getFollowerIds())) {
                    Map<Long, FollowerCheckRespVo.DisabledInfoVo> disabledFollowers = followerUserService
                            .getDisabledUsers(rule.getFollowerIds(), user.getOrgId());
                    if (CollUtil.isNotEmpty(disabledFollowers)) {
                        hasDisabledInRule = true;
                        ruleDisabled.setDisabledFollowers(new ArrayList<>(disabledFollowers.values()));
                    }
                }

                if (hasDisabledInRule) {
                    ruleDisabledList.add(ruleDisabled);
                    respVo.setHasDisabled(true);
                }
                index++;
            }

            if (CollUtil.isNotEmpty(ruleDisabledList)) {
                respVo.setDisabledRuleTargets(ruleDisabledList);
            }
        }

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 保存跟单配置
     *
     * @param reqVo 请求参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveConfig(FollowerConfigSaveReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 1. 参数校验
        BaseResult<Object> validateResult = validateSaveReq(reqVo);
        if (!validateResult.isSuccess()) {
            return validateResult;
        }

        // 2. 校验版本号(乐观锁)
        Integer orderType = reqVo.getOrderType() != null ? reqVo.getOrderType() : 1;
        FollowerConfig existConfig = getBaseMapper().selectByOrgIdAndOrderType(user.getOrgId(), user.getTenantId(), orderType);
        if (existConfig == null) {
            existConfig = initDefaultConfig(user, orderType);
        }

        if (!Objects.equals(existConfig.getVersion(), reqVo.getVersion())) {
            // 查询是谁在什么时间修改的
            FollowerConfigLog lastLog = followerConfigLogService.getLastLog(existConfig.getId());
            String operatorName = lastLog != null ? lastLog.getOperatorName() : "未知";
            String operateTime = lastLog != null ?
                    String.format("%tH:%<tM", lastLog.getOperationTime()) : "";
            return BaseResult.ofFailWithArgs(FollowerErrorCode.VERSION_CONFLICT, operatorName, operateTime);
        }

        // 3. 校验指定管理人员是否禁用
        if (reqVo.getManagerUserId() != null) {
            if (followerUserService.isUserDisabled(reqVo.getManagerUserId(), user.getOrgId())) {
                return BaseResult.ofFail(FollowerErrorCode.MANAGER_DISABLED);
            }
        }

        // 4. 保存主配置
        FollowerConfig config = new FollowerConfig();
        BeanUtil.copyProperties(reqVo, config);
        config.setId(existConfig.getId());
        config.setOrgId(user.getOrgId());
        config.setTenantId(user.getTenantId());
        config.setVersion(reqVo.getVersion());
        config.setRepurchaseRule(reqVo.getRepurchaseRule() == null ? 0 : reqVo.getRepurchaseRule());
        config.setDistributionRule(reqVo.getDistributionRule() == null ? 0 : reqVo.getDistributionRule());
        config.setSourceOrderAllocationRule(reqVo.getSourceOrderAllocationRule() == null ? 0 : reqVo.getSourceOrderAllocationRule());
        config.setInquirySupportRule(reqVo.getInquirySupportRule() == null ? 0 : reqVo.getInquirySupportRule());
        config.setSalesAllocationRule(reqVo.getSalesAllocationRule() == null ? 0 : reqVo.getSalesAllocationRule());
        config.setAllocationRuleType(reqVo.getAllocationRuleType());
        config.setSupplyChainScopes(CollUtil.join(reqVo.getSupplyChainScopes(), StrPool.COMMA));
        config.setLogisticsScopes(CollUtil.join(reqVo.getLogisticsScopes(), StrPool.COMMA));
        config.setUpdateBy(user.getUserId());
        config.setUpdateTime(new Date());

        // 分配序号和时间已迁移到 Redis，不再存入数据库

        // 乐观锁更新
        int updateCount = getBaseMapper().updateByIdWithVersion(config);
        if (updateCount == 0) {
            // 查询最新修改人信息
            FollowerConfigLog lastLog = followerConfigLogService.getLastLog(existConfig.getId());
            String operatorName = lastLog != null ? lastLog.getOperatorName() : "未知";
            String operateTime = lastLog != null ?
                    String.format("%tH:%<tM", lastLog.getOperationTime()) : "";
            return BaseResult.ofFailWithArgs(FollowerErrorCode.VERSION_CONFLICT, operatorName, operateTime);
        }

        // 5. 保存跟单人员清单
        followerConfigUserService.saveUsers(config.getId(), reqVo.getFollowerUserIds(), user);

        // 6. 保存定向分配规则(如果是定向分配类型)
        if (FollowerAllocationRuleTypeEnum.DIRECT.getCode().equals(reqVo.getAllocationRuleType())) {
            followerDirectRuleService.saveRules(config.getId(), reqVo.getDirectRules(), user);
        }

        // 7. 记录变更日志
        followerConfigLogService.saveLog(existConfig, config, user);

        // 8. 删除缓存
        String realKey = RedisDataKeyEnum.FOLLOWER_CONFIG.getRealKey(user.getTenantId(), user.getOrgId(), config.getOrderType());
        RedisUtil.delete(realKey);

        // 9. 自动给跟单相关人员添加客户档案、供货商档案菜单权限
        followerPermissionService.autoGrantArchivePermission(reqVo, user.getOrgId(), user.getTenantId());

        return BaseResult.ofSuccess();
    }

    /**
     * 初始化默认配置
     *
     * @param user      当前用户
     * @param orderType 订单类型：1-内销，2-出口
     * @return 默认配置
     */
    private FollowerConfig initDefaultConfig(SecurityUserInfo user, Integer orderType) {
        FollowerConfig config = new FollowerConfig();
        config.setOrgId(user.getOrgId());
        config.setTenantId(user.getTenantId());
        config.setOrderType(orderType);
        config.setConfigSwitch(0);
        config.setViewArchivePermission(0);
        config.setSelectAllArchive(0);
        config.setSupplyChainScopes(CollUtil.join(FollowerScopeEnum.getSupplyChainScopes()
                .stream().map(v -> v.getBillTypeEnum().getValue()).toList(), StrPool.COMMA));
        config.setLogisticsScopes(CollUtil.join(FollowerScopeEnum.getLogisticsScopes()
                .stream().map(v -> v.getBillTypeEnum().getValue()).toList(), StrPool.COMMA));
        config.setRepurchaseRule(1);
        config.setSalesAllocationRule(1);
        config.setAllocationRuleType(FollowerAllocationRuleTypeEnum.ROTATION.getCode());
        config.setManagerUserEnabled(0);
        config.setVersion(1);
        config.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        config.setCreateBy(user.getUserId());
        config.setCreateTime(new Date());
        config.setUpdateBy(user.getUserId());
        config.setUpdateTime(new Date());

        baseMapper.insert(config);
        return config;
    }

    /**
     * 转换为响应VO
     *
     * @param config 配置实体
     * @param user   当前用户
     * @return 响应VO
     */
    private FollowerConfigRespVo convertToRespVo(FollowerConfig config, SecurityUserInfo user) {
        FollowerConfigRespVo respVo = new FollowerConfigRespVo();
        respVo.setId(config.getId());
        respVo.setVersion(config.getVersion());
        respVo.setConfigSwitch(config.getConfigSwitch());
        respVo.setViewArchivePermission(config.getViewArchivePermission());
        respVo.setSelectAllArchive(config.getSelectAllArchive());

        // 解析跟单范围
        if (CharSequenceUtil.isNotBlank(config.getSupplyChainScopes())) {
            respVo.setSupplyChainScopes(Arrays.stream(config.getSupplyChainScopes().split(StrPool.COMMA))
                    .map(Integer::parseInt).toList());
        } else {
            respVo.setSupplyChainScopes(new ArrayList<>());
        }
        if (CharSequenceUtil.isNotBlank(config.getLogisticsScopes())) {
            respVo.setLogisticsScopes(Arrays.stream(config.getLogisticsScopes().split(StrPool.COMMA))
                    .map(Integer::parseInt).toList());
        } else {
            respVo.setLogisticsScopes(new ArrayList<>());
        }

        respVo.setManagerUserId(config.getManagerUserId());
        respVo.setManagerUserEnabled(config.getManagerUserEnabled());
        respVo.setRepurchaseRule(config.getRepurchaseRule());
        respVo.setInquirySupportRule(config.getInquirySupportRule());
        respVo.setSourceOrderAllocationRule(config.getSourceOrderAllocationRule());
        respVo.setDistributionRule(config.getDistributionRule());
        respVo.setSalesAllocationRule(config.getSalesAllocationRule());
        respVo.setAllocationRuleType(config.getAllocationRuleType());

        // 查询跟单人员（批量查询已优化）
        List<FollowerConfigUser> userList = followerConfigUserService.getUsersByConfigId(config.getId());
        respVo.setFollowerUsers(followerUserService.convertToUserRespList(userList, user.getOrgId()));

        // 查询指定管理人员（合并为一次查询，避免两次getById）
        if (config.getManagerUserId() != null) {
            SysUser managerUser = sysUserService.getById(config.getManagerUserId());
            if (managerUser != null) {
                respVo.setManagerUserName(managerUser.getRealName());
                respVo.setManagerUserDisabled(managerUser.getUserStatus() != null
                        && managerUser.getUserStatus() != EnableDisableEnum.ENABLE.getValue());
            } else {
                respVo.setManagerUserName("未知用户");
                respVo.setManagerUserDisabled(true);
            }
        }

        List<FollowerDirectRule> rules = followerDirectRuleService.getRulesByConfigId(config.getId());
        respVo.setDirectRules(followerDirectRuleService.convertToRuleRespList(rules, user.getOrgId()));

        return respVo;
    }

    /**
     * 获取配置开关状态、以及目标单据类型是否在跟单范围（带Redis缓存）
     * 缓存中存储JSON字符串，反序列化为FollowerConfig
     *
     * @param orgId          组织ID
     * @param tenantId       租户ID
     * @param saleType       销售类型        销售类型：1-内销，2-出口
     * @param targetBillType 目标单据类型
     * @return 开关状态
     */
    public boolean isConfigEnabledAndBillTypeInScope(Long orgId, Long tenantId, Integer saleType, Integer targetBillType) {
        String realKey = RedisDataKeyEnum.FOLLOWER_CONFIG.getRealKey(tenantId, orgId, saleType);
        // 先从缓存获取
        if (RedisUtil.hasKey(realKey)) {
            try {
                String cachedJson = RedisUtil.strGet(realKey);
                if (StrUtil.isNotBlank(cachedJson)) {
                    FollowerConfig cached = JSONUtil.toBean(cachedJson, FollowerConfig.class);
                    return isABoolean(targetBillType, cached);
                }
            } catch (Exception e) {
                log.warn("读取跟单配置缓存失败, key={}", realKey, e);
            }
        }

        // 缓存未命中，从数据库获取
        FollowerConfig config = getBaseMapper().selectByOrgId(orgId, tenantId);
        if (config != null) {
            // 写入缓存（存JSON字符串，避免类型转换问题）
            RedisUtil.strSet(realKey, JSONUtil.toJsonStr(config), RedisDataKeyEnum.FOLLOWER_CONFIG.getExpire());
            return isABoolean(targetBillType, config);
        }
        return false;
    }

    /**
     * 获取配置开关状态（带Redis缓存）
     * 缓存中存储JSON字符串，反序列化为FollowerConfig
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param saleType 销售类型        销售类型：1-内销，2-出口
     * @return 开关状态
     */
    public boolean isConfigEnabled(Long orgId, Long tenantId, Integer saleType) {
        String realKey = RedisDataKeyEnum.FOLLOWER_CONFIG.getRealKey(tenantId, orgId, saleType);
        // 先从缓存获取
        if (RedisUtil.hasKey(realKey)) {
            try {
                String cachedJson = RedisUtil.strGet(realKey);
                if (StrUtil.isNotBlank(cachedJson)) {
                    FollowerConfig cached = JSONUtil.toBean(cachedJson, FollowerConfig.class);
                    return cached.getConfigSwitch() != null && cached.getConfigSwitch() == 1;
                }
            } catch (Exception e) {
                log.warn("读取跟单配置缓存失败, key={}", realKey, e);
            }
        }

        // 缓存未命中，从数据库获取
        FollowerConfig config = getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, saleType);
        if (config != null) {
            // 写入缓存（存JSON字符串，避免类型转换问题）
            RedisUtil.strSet(realKey, JSONUtil.toJsonStr(config), RedisDataKeyEnum.FOLLOWER_CONFIG.getExpire());
            return config.getConfigSwitch() != null && config.getConfigSwitch() == 1;
        }
        return false;
    }

    /**
     * 获取查看档案权限开关
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 开关状态
     */
    public boolean isViewArchiveEnabled(Long orgId, Long tenantId, Integer saleType) {
        FollowerConfig config = getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, saleType);
        return config != null && config.getViewArchivePermission() != null && config.getViewArchivePermission() == 1;
    }
}
