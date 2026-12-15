package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.mail.api.message.MailMessage;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.SysParamCachePrefix;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysParamValueTypeEnum;
import com.huake.erp.model.system.event.SaleOrderCompleteParamChangedEvent;
import com.huake.erp.model.system.vo.resp.SysModuleParamSettingVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.system.vo.resp.WmsTransitDisableCheckRespVo;
import com.huake.erp.system.vo.req.SysParamSettingSetReqVo;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.service.SysTenantExpansionService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 系统自定义参数(SysParamSetting)表服务实现类
 *
 * @author sunxk
 * @since 2023-04-01
 */
@Service
@Slf4j
public class SysParamSettingService extends ServiceImpl<SysParamSettingMapper, SysParamSetting> {

    private static final String BATCH_MANAGEMENT_SWITCH_KEY = "IS_ENABLED_BATCH_MANAGEMENT";
    private static final String OUTBOUND_ALLOCATION_STRATEGY_KEY = "WAREHOUSE_OUTBOUND_ALLOCATION_STRATEGY";
    private static final String TRANSIT_SWITCH_KEY = "IS_ENABLED_IN_TRANSIT_INVENTORY";

    private static final int MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_LOWER_BOUND = 30;
    private static final int MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_UPPER_BOUND = 300;
    private static final int MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_LOWER_BOUND = 360;
    private static final int MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_UPPER_BOUND = 900;

    /**
     * 销售订单完成条件参数允许的取值：1已出运、2已收款、3已开票。
     */
    private static final Set<Integer> SALE_ORDER_COMPLETED_CONDITION_VALUES = Set.of(1, 2, 3);

    @Resource
    private SysParamSettingMapper sysParamSettingMapper;
    @Resource
    private OutboxService outboxService;
    @Resource
    private MessageSource messageSource;
    @Resource
    private SysTenantExpansionService tenantExpansionService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private WmsSystemParameterCheckService wmsSystemParameterCheckService;
    @Resource
    private CrmFollowupLedgerService crmFollowupLedgerService;
    @Resource
    private CrmFollowupSettingsService crmFollowupSettingsService;

    /**
     * 通过ID查询单条数据
     *
     * @param moduleId 主键
     * @return 实例对象
     */
    public BaseResult<List<SysModuleParamSettingVo>> getListByModuleId(Long moduleId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        List<SysModuleParamSettingVo> settingVos = Lists.newArrayList();
        List<SysParamSetting> sysParamSettings = sysParamSettingMapper.getListByModuleId(moduleId, orgId);
        handleData(moduleId, sysParamSettings);
        if (CollUtil.isNotEmpty(sysParamSettings)) {
            LinkedHashMap<String, List<SysParamSetting>> listMap = sysParamSettings.stream()
                    .collect(Collectors.groupingBy(
                            SysParamSetting::getMenuName, LinkedHashMap::new, Collectors.toList()));
            listMap.forEach((k, v) -> {
                SysModuleParamSettingVo vo = new SysModuleParamSettingVo();
                vo.setMenuName(k);
                vo.setMenuKey(v.get(0).getMenuKey());
                vo.setParamSettings(v);
                settingVos.add(vo);
            });
            // 国际化处理
            applyParamSettingI18n(settingVos);
        }
        return BaseResult.ofSuccess(settingVos);
    }

    /**
     * 应用参数设置国际化处理
     *
     * @param settingVos 参数设置列表
     */
    private void applyParamSettingI18n(List<SysModuleParamSettingVo> settingVos) {
        if (settingVos == null || settingVos.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (SysModuleParamSettingVo vo : settingVos) {
            if (vo == null) {
                continue;
            }
            // 处理菜单名称国际化
            if (StringUtils.isNotBlank(vo.getMenuKey())) {
                String menuNameKey = "menu." + vo.getMenuKey();
                String i18nMenuName = messageSource.getMessage(menuNameKey, null, vo.getMenuName(), locale);
                vo.setMenuName(i18nMenuName);
            }
            // 处理参数设置列表的国际化
            if (vo.getParamSettings() != null && !vo.getParamSettings().isEmpty()) {
                for (SysParamSetting setting : vo.getParamSettings()) {
                    if (setting == null) {
                        continue;
                    }
                    // 处理菜单名称国际化
                    if (StringUtils.isNotBlank(setting.getMenuKey())) {
                        String menuNameKey = "menu." + setting.getMenuKey();
                        String i18nMenuName = messageSource.getMessage(menuNameKey, null, setting.getMenuName(), locale);
                        setting.setMenuName(i18nMenuName);
                    }
                    // 处理参数标签国际化
                    if (StringUtils.isNotBlank(setting.getParamKey()) && StringUtils.isNotBlank(setting.getParamLabel())) {
                        String paramLabelKey = "param." + setting.getParamKey() + ".label";
                        String i18nParamLabel = messageSource.getMessage(paramLabelKey, null, setting.getParamLabel(), locale);
                        setting.setParamLabel(i18nParamLabel);
                    }
                    // 处理参数子标签国际化
                    if (StringUtils.isNotBlank(setting.getParamKey()) && StringUtils.isNotBlank(setting.getParamSubLabel())) {
                        String paramSubLabelKey = "param." + setting.getParamKey() + ".subLabel";
                        String i18nParamSubLabel = messageSource.getMessage(
                                paramSubLabelKey, new Object[]{setting.getParamValue()},
                                setting.getParamSubLabel(), locale);
                        setting.setParamSubLabel(i18nParamSubLabel);
                    }
                }
            }
        }
    }

    /**
     * 特殊数据处理
     *
     * @param moduleId         类型
     * @param sysParamSettings 数据
     */
    private void handleData(Long moduleId, List<SysParamSetting> sysParamSettings) {
        if (CollUtil.isEmpty(sysParamSettings)) {
            return;
        }
        for (SysParamSetting sysParamSetting : sysParamSettings) {
            String value = CharSequenceUtil.blankToDefault(sysParamSetting.getParamValue(), StringUtils.EMPTY);
            if (Objects.equals(sysParamSetting.getParamValueType(), SysParamValueTypeEnum.FLOAT.getType())
                    || Objects.equals(sysParamSetting.getParamValueType(), SysParamValueTypeEnum.PERCENTAGE.getType())) {
                BigDecimal bigDecimal = new BigDecimal(value);
                sysParamSetting.setParamValue(bigDecimal.stripTrailingZeros().toPlainString());
            }
        }
        // 拼接信息特殊处理
        if (Objects.equals(moduleId, NumberConstants.LONG_FIVE)
                || Objects.equals(moduleId, NumberConstants.LONG_SIX)
                || Objects.equals(moduleId, NumberConstants.LONG_TEN)) {
            for (SysParamSetting sysParamSetting : sysParamSettings) {
                String value = CharSequenceUtil.blankToDefault(sysParamSetting.getParamValue(), StringUtils.EMPTY);
                if (CharSequenceUtil.isNotBlank(sysParamSetting.getParamSubLabel())) {
                    sysParamSetting.setParamSubLabel(String.format(sysParamSetting.getParamSubLabel(), value));
                }
            }
        }
    }

    /**
     * 保存系统参数的公共入口。
     *
     * <p>Controller 只接收专用请求 VO；实体由服务端重新组装，客户端提交的组织、租户、
     * 展示字段和隐藏状态不会进入持久化上下文。</p>
     *
     * @param request 系统参数请求
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> setValue(SysParamSettingSetReqVo request) {
        if (request == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SysParamSetting paramSetting = new SysParamSetting();
        paramSetting.setParamKey(request.getParamKey());
        paramSetting.setParamValue(request.getParamValue());
        // 非 WMS 历史参数仍兼容旧页面传入的类型；WMS 参数在专用分支内强制覆盖。
        paramSetting.setParamValueType(request.getParamValueType());
        return setValueEntity(paramSetting);
    }

    /**
     * 执行实体级参数校验和保存，实体只允许由服务端构造。
     *
     * @param paramSetting 服务端组装的参数实体
     * @return 保存结果
     */
    private BaseResult<Boolean> setValueEntity(SysParamSetting paramSetting) {
        if (paramSetting == null || StrUtil.isBlank(paramSetting.getParamKey())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (TRANSIT_SWITCH_KEY.equals(paramSetting.getParamKey())) {
            return setTransitControlParam(SecurityUtil.getUser(), paramSetting.getParamValue());
        }
        boolean massSingleShowIntervalParam = isMailMassSingleShowIntervalParam(paramSetting.getParamKey());
        if (massSingleShowIntervalParam && StrUtil.isBlank(paramSetting.getParamValue())) {
            return BaseResult.ofFail(AdminErrorCode.PARAMETER_VALUE_CANNOT_BE_EMPTY);
        }
        if (massSingleShowIntervalParam && !validateAndNormalizeMailMassSingleShowIntervalParam(paramSetting)) {
            return BaseResult.ofFail(AdminErrorCode.PARAMETER_FORMAT_ERROR);
        }
        // 本位币切换仅允许通过专用计划接口，通用参数入口不得直接改值。
        if (isOrgBaseCurrencyParam(paramSetting.getParamKey())) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_USE_SWITCH_API);
        }
        if (!Objects.equals(paramSetting.getParamValueType(), SysParamValueTypeEnum.CHECKBOX.getType()) && StrUtil.isEmpty(paramSetting.getParamValue())) {
            return BaseResult.ofFail(AdminErrorCode.PARAMETER_VALUE_CANNOT_BE_EMPTY);
        }
        if (!checkParamValid(paramSetting)) {
            return BaseResult.ofFail(AdminErrorCode.PARAMETER_FORMAT_ERROR);
        }
        if (!isValidSaleOrderCompletedConditions(paramSetting)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39731);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        validateOutboundAllocationStrategy(paramSetting, user);
        if (Objects.equals(paramSetting.getParamValueType(), SysParamValueTypeEnum.FLOAT.getType())
                || Objects.equals(paramSetting.getParamValueType(), SysParamValueTypeEnum.PERCENTAGE.getType())) {
            BigDecimal bigDecimal = new BigDecimal(paramSetting.getParamValue());
            paramSetting.setParamValue(bigDecimal.stripTrailingZeros().toPlainString());
        }
        String paramKey = paramSetting.getParamKey();
        boolean crmDeadline = CrmFollowupSettingsService.affectsDeadlines(paramKey);
        if (crmDeadline) {
            try {
                CrmFollowupSettingsService.warningAdvanceDays(paramSetting.getParamValue());
            } catch (NumberFormatException e) {
                log.warn("客户期限参数格式不正确，orgId={}, paramKey={}", user.getOrgId(), paramKey);
                return BaseResult.ofFail(AdminErrorCode.PARAMETER_FORMAT_ERROR);
            }
            crmFollowupLedgerService.lockWarningOrganization(user.getOrgId(), user.getTenantId());
        }
        SysParamSetting sysParamSetting = crmDeadline
                ? sysParamSettingMapper.lockCrmFollowupSetting(user.getOrgId(), user.getTenantId(), paramKey)
                : getCustomSettingByParamKey(paramKey);
        Integer previousDeadlineDays = crmDeadline ? crmFollowupSettingsService
                .lockDeadlineDays(user.getOrgId(), user.getTenantId()).get(paramKey) : null;
        String oldValue = sysParamSetting == null ? null : sysParamSetting.getParamValue();
        if (Objects.isNull(sysParamSetting)) {
            paramSetting.setOrgId(user.getOrgId());
            paramSetting.setTenantId(user.getTenantId());
            sysParamSettingMapper.insert(paramSetting);
        } else {
            CopyOptions copyOptions = new CopyOptions();
            copyOptions.ignoreNullValue();
            BeanUtil.copyProperties(paramSetting, sysParamSetting, copyOptions);
            sysParamSettingMapper.updateById(sysParamSetting);
        }
        if (crmDeadline && !Objects.equals(previousDeadlineDays,
                CrmFollowupSettingsService.warningAdvanceDays(paramSetting.getParamValue()))) {
            crmFollowupLedgerService.recalculateActiveDeadlines(user.getOrgId(), user.getTenantId(), null, null, paramKey);
        }
        // 缓存redis
        String key = SysParamCachePrefix.buildSysParamKey(user.getTenantId(), user.getOrgId());
        RedisUtil.hashDelByKeyAndHashKey(key, paramSetting.getParamKey());
        // 防止并发读取在事务提交前将旧值重新写入参数缓存。
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                RedisUtil.hashDelByKeyAndHashKey(key, paramSetting.getParamKey());
            }
        });
        // 刷新小数位设置缓存
        SystemConfigCache.refreshCache();
        handleMailAccountJunkSwitch(paramSetting, user.getOrgId());
        publishSaleOrderCompleteParamChangedEvent(paramSetting, oldValue, user);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 校验销售订单完成条件参数：至少勾选一项，取值只能是1已出运、2已收款、3已开票，且不允许重复。
     *
     * @param paramSetting 待保存的设置项
     * @return true表示合法
     */
    private boolean isValidSaleOrderCompletedConditions(SysParamSetting paramSetting) {
        if (!Objects.equals(SysParamKeyEnum.SALE_ORDER_COMPLETED_CONDITIONS.getParamKey(), paramSetting.getParamKey())) {
            return true;
        }
        String paramValue = paramSetting.getParamValue();
        if (CharSequenceUtil.isBlank(paramValue)) {
            return false;
        }
        Set<String> checkedValues = new HashSet<>();
        for (String value : paramValue.split(StrUtil.COMMA)) {
            String trimmed = value.trim();
            if (!NumberUtil.isInteger(trimmed)
                    || !SALE_ORDER_COMPLETED_CONDITION_VALUES.contains(Integer.valueOf(trimmed))
                    || !checkedValues.add(trimmed)) {
                return false;
            }
        }
        return !checkedValues.isEmpty();
    }

    /**
     * 销售订单完成条件参数保存成功后发布变更事件，业务侧监听并按新条件重算存量订单完成状态。
     *
     * @param paramSetting 本次保存的设置项
     * @param oldValue     变更前的参数值
     * @param user         当前操作用户
     */
    private void publishSaleOrderCompleteParamChangedEvent(SysParamSetting paramSetting, String oldValue, SecurityUserInfo user) {
        if (!Objects.equals(SysParamKeyEnum.SALE_ORDER_COMPLETED_CONDITIONS.getParamKey(), paramSetting.getParamKey())) {
            return;
        }
        String newValue = paramSetting.getParamValue();
        if (Objects.equals(oldValue, newValue)) {
            return;
        }
        applicationEventPublisher.publishEvent(new SaleOrderCompleteParamChangedEvent(
                user.getOrgId(), user.getTenantId(), oldValue, newValue));
    }

    /**
     * 校验仓储出库分配策略与组织批次管理开关的依赖关系。
     *
     * @param paramSetting 待保存参数
     * @param user         当前用户
     */
    private void validateOutboundAllocationStrategy(SysParamSetting paramSetting, SecurityUserInfo user) {
        if (!OUTBOUND_ALLOCATION_STRATEGY_KEY.equals(paramSetting.getParamKey())
                || !"FEFO".equalsIgnoreCase(StrUtil.trim(paramSetting.getParamValue()))) {
            return;
        }
        SysParamSetting batchSetting = sysParamSettingMapper.getByParamKeyOrgAndTenant(
                BATCH_MANAGEMENT_SWITCH_KEY, user.getOrgId(), user.getTenantId());
        if (batchSetting == null
                || !"true".equalsIgnoreCase(StrUtil.trim(batchSetting.getParamValue()))) {
            throw new ServiceException(WmsErrorCode.FEFO_REQUIRES_BATCH_MANAGEMENT);
        }
    }

    /** 在途开关状态机。 */
    private BaseResult<Boolean> setTransitControlParam(SecurityUserInfo user, String targetEnabled) {
        String lockKey = "wms:param:transit:" + user.getOrgId();
        Boolean locked = RedisUtil.tryLock(lockKey, 1, 60, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            throw new ServiceException(WmsErrorCode.IN_TRANSIT_DISABLE_BLOCKED);
        }
        try {
            if ("true".equals(targetEnabled)) {
                savePublicWmsSwitch(user, TRANSIT_SWITCH_KEY, true);
                return BaseResult.ofSuccess(true);
            }
            WmsTransitDisableCheckRespVo check = wmsSystemParameterCheckService.checkTransitDisable();
            if (!Boolean.TRUE.equals(check.getCanDisable())) {
                throw new ServiceException(WmsErrorCode.IN_TRANSIT_DISABLE_BLOCKED);
            }
            savePublicWmsSwitch(user, TRANSIT_SWITCH_KEY, false);
            return BaseResult.ofSuccess(true);
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }

    /** 系统参数页在途关闭检查。 */
    public BaseResult<WmsTransitDisableCheckRespVo> checkInTransitDisable() {
        return BaseResult.ofSuccess(wmsSystemParameterCheckService.checkTransitDisable());
    }

    private void savePublicWmsSwitch(SecurityUserInfo user, String key, boolean value) {
        SysParamSetting setting = getCustomSettingByParamKey(key);
        if (setting == null) {
            setting = new SysParamSetting();
            setting.setParamKey(key);
            setting.setOrgId(user.getOrgId());
            setting.setTenantId(user.getTenantId());
            setting.setParamValueType(SysParamValueTypeEnum.BOOLEAN_SWITCH.getType());
            setting.setParamValue(Boolean.toString(value));
            sysParamSettingMapper.insert(setting);
        } else {
            setting.setParamValue(Boolean.toString(value));
            setting.setParamValueType(SysParamValueTypeEnum.BOOLEAN_SWITCH.getType());
            sysParamSettingMapper.updateById(setting);
        }
        RedisUtil.hashDelByKeyAndHashKey(SysParamCachePrefix.buildSysParamKey(user.getTenantId(), user.getOrgId()), key);
        SystemConfigCache.refreshCache();
    }

    /**
     * 校验群发单显发送间隔，并以服务端定义的整数类型覆盖客户端传值类型。
     */
    boolean validateAndNormalizeMailMassSingleShowIntervalParam(SysParamSetting paramSetting) {
        String paramKey = paramSetting.getParamKey();
        if (!isMailMassSingleShowIntervalParam(paramKey)) {
            return true;
        }
        String paramValue = paramSetting.getParamValue();
        if (CharSequenceUtil.isBlank(paramValue) || !NumberUtil.isInteger(paramValue)) {
            return false;
        }

        final int intervalSeconds;
        try {
            intervalSeconds = Integer.parseInt(paramValue);
        } catch (NumberFormatException e) {
            return false;
        }

        boolean valid;
        if (Objects.equals(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(), paramKey)) {
            valid = intervalSeconds >= MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_LOWER_BOUND
                    && intervalSeconds <= MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_UPPER_BOUND;
        } else {
            valid = intervalSeconds >= MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_LOWER_BOUND
                    && intervalSeconds <= MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_UPPER_BOUND;
        }
        if (valid) {
            paramSetting.setParamValue(String.valueOf(intervalSeconds));
            paramSetting.setParamValueType(SysParamValueTypeEnum.NUMBER.getType());
        }
        return valid;
    }

    private boolean isMailMassSingleShowIntervalParam(String paramKey) {
        return Objects.equals(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS.getParamKey(), paramKey)
                || Objects.equals(SysParamKeyEnum.MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS.getParamKey(), paramKey);
    }

    /**
     * 是否组织本位币参数（GGXM-2285）。
     */
    private boolean isOrgBaseCurrencyParam(String paramKey) {
        return Objects.equals(SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey(), paramKey);
    }

    /**
     * 关闭组织的垃圾邮件开关
     *
     * @param paramSetting 系统设置项
     */
    private void handleMailAccountJunkSwitch(SysParamSetting paramSetting, Long orgId) {
        // 仅处理垃圾邮件接收开关，其他参数（含批次开关等 WMS 参数）不发送邮件消息
        if (!Objects.equals(SysParamKeyEnum.MAIL_JUNK_RECEIVE.getParamKey(), paramSetting.getParamKey())) {
            return;
        }
        if (!BooleanUtil.toBoolean(paramSetting.getParamValue())) {
            return;
        }
        outboxService.sendMessage(orgId, MailMessage.closeJunkSwitch());
//        remoteMailAccountInfoService.closeJunkSwitch(orgId);
    }


    private boolean checkParamValid(SysParamSetting paramSetting) {
        SysParamValueTypeEnum typeEnum = SysParamValueTypeEnum.getEnumByType(paramSetting.getParamValueType());
        String paramValue = paramSetting.getParamValue();
        if (ObjectUtil.isNotNull(typeEnum)) {
            return switch (typeEnum) {
                // 布尔型
                case BOOLEAN, BOOLEAN_SWITCH -> CollUtil.newArrayList("true", "false").contains(paramValue);
                // 字符串
                case STRING -> true;
                // 整数形
                case NUMBER, DROPLIST -> NumberUtil.isInteger(paramValue);
                // 浮点型
                case FLOAT -> NumberUtil.isNumber(paramValue);
                //百分比
                case PERCENTAGE -> NumberUtil.isNumber(paramValue);
                // 时分型
                case HOUR_MIN -> paramValue.matches("(0\\d{1}|1\\d{1}|2[0-3]):([0-5]\\d{1})");
                // 小数型
                case BIGDECIMAL -> NumberUtil.isNumber(paramValue);
                // 单选型
                case RADIO -> true;
                // 多选型
                case CHECKBOX -> true;
            };
        } else {
            return false;
        }
    }

    /**
     * 查询该组织当前参数的设置项
     *
     * @param paramKey 设置项key
     * @return #{@link SysParamSetting}
     */
    private SysParamSetting getCustomSettingByParamKey(String paramKey) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<SysParamSetting> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysParamSetting::getParamKey, paramKey);
        lqw.eq(SysParamSetting::getTenantId, user.getTenantId());
        lqw.eq(SysParamSetting::getOrgId, user.getOrgId());
        return sysParamSettingMapper.selectOne(lqw);
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @param orgId    组织id
     * @return #{@link SysParamSetting}
     */
    public SysParamSetting getParamValueByKeyAndOrg(String paramKey, Long orgId) {
        // 优先查询redis缓存
        return getParamValueByKeyAndOrg(paramKey, orgId, SecurityUtil.getUser().getTenantId());
    }

    public SysParamSetting getParamValueByKeyAndOrgForJob(String paramKey, Long orgId, Long tenantId) {
        // 优先查询redis缓存
        return getParamValueByKeyAndOrg(paramKey, orgId, tenantId);
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return #{@link SysParamSetting}
     */
    public SysParamSetting getParamValueByKeyAndOrg(String paramKey, Long orgId, Long tenantId) {
        if (CharSequenceUtil.isBlank(paramKey) || Objects.isNull(orgId) || Objects.isNull(tenantId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        if (SysParamKeyEnum.IN_QUALITY_INSPECTION.getParamKey().equals(paramKey) || SysParamKeyEnum.OUT_QUALITY_INSPECTION.getParamKey().equals(paramKey)) {
            // 出入库质检参数专业版不开启 因为其他版本出入库质检默认开启 因为冲突 所以此处这样处理
            SysTenantExpansion tenantExpansion = tenantExpansionService.getById(tenantId);
            if (Objects.nonNull(tenantExpansion) && PvEnum.SAAS_PROFESSIONAL.getValue().equals(tenantExpansion.getPvId())) {
                SysParamSetting paramSetting = new SysParamSetting();
                paramSetting.setParamKey(paramKey);
                paramSetting.setParamValue("false");
                paramSetting.setParamValueType(0);
                return paramSetting;
            }
        }
        // 优先查询redis缓存
        String key = SysParamCachePrefix.buildSysParamKey(tenantId, orgId);
        SysParamSetting setting = RedisUtil.hashGet(key, paramKey);
        if (Objects.nonNull(setting)) {
            return setting;
        }
        if (isMailMassSingleShowIntervalParam(paramKey)) {
            setting = sysParamSettingMapper.getByParamKeyOrgAndTenant(paramKey, orgId, tenantId);
        } else {
            setting = sysParamSettingMapper.getByParamKeyAndOrgId(paramKey, orgId);
        }
        if (Objects.isNull(setting)) {
            throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG);
        }
        if (Objects.equals(SysParamValueTypeEnum.PERCENTAGE.getType(), setting.getParamValueType())) {
            BigDecimal bigDecimalVal = new BigDecimal(setting.getParamValue());
            setting.setParamValue(String.valueOf(bigDecimalVal.divide(NumberConstants.DECIMAL_ONE_HUNDRED,
                    NumberConstants.FOUR,
                    RoundingMode.HALF_UP)));
        }
        RedisUtil.hashSet(key, paramKey, setting);
        return setting;
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @return #{@link SysParamSetting}
     */
    public BaseResult<SysParamSetting> getParamValue(String paramKey) {
        return BaseResult.ofSuccess(getParamSettingValue(paramKey));
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @return #{@link SysParamSetting}
     */
    public SysParamSetting getParamSettingValue(String paramKey) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return getParamValueByKeyAndOrg(paramKey, user.getOrgId());
    }

    /**
     * 获取BigDecimal 数据 默认返回 1 适用于特定场合 请谨慎使用
     *
     * @param paramKey 参数key
     * @param orgId    组织id
     * @return 返回数据
     */
    public BigDecimal getBigDecimalValue(SysParamKeyEnum paramKey, Long orgId) {
        SysParamSetting paramSetting = getParamValueByKeyAndOrg(paramKey.getParamKey(), orgId);
        if (Objects.isNull(paramSetting)) {
            return BigDecimal.ONE;
        }
        String paramValue = paramSetting.getParamValue();
        if (StringUtils.isBlank(paramValue)) {
            return BigDecimal.ONE;
        }
        return new BigDecimal(paramValue);
    }

    /**
     * 获取Boolean 数据 默认返回 false 适用于特定场合 请谨慎使用
     *
     * @param paramKey 参数key
     * @param orgId    组织id
     * @return 返回数据
     */
    public Boolean getBooleanValue(SysParamKeyEnum paramKey, Long orgId) {
        SysParamSetting paramSetting = getParamValueByKeyAndOrg(paramKey.getParamKey(), orgId);
        if (Objects.isNull(paramSetting)) {
            return Boolean.FALSE;
        }
        String paramValue = paramSetting.getParamValue();
        if (StringUtils.isBlank(paramValue)) {
            return Boolean.FALSE;
        }
        return Boolean.valueOf(paramValue);
    }

    public BaseResult<List<CurrUserMenuRespVo>> getModuleList() {
        List<CurrUserMenuRespVo> menuList = sysParamSettingMapper.getHaveParamsModuleList(SecurityUtil.getUser().getPvId());
        // 国际化处理
        applyMenuNameI18n(menuList);
        return BaseResult.ofSuccess(menuList);
    }

    /**
     * 应用菜单名称国际化处理
     *
     * @param menuList 菜单列表
     */
    private void applyMenuNameI18n(List<CurrUserMenuRespVo> menuList) {
        if (menuList == null || menuList.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (CurrUserMenuRespVo menu : menuList) {
            if (menu != null && menu.getMenuId() != null && StringUtils.isNotBlank(menu.getMenuName())) {
                String menuKey = "menu." + menu.getMenuId();
                String i18nMenuName = messageSource.getMessage(menuKey, null, menu.getMenuName(), locale);
                menu.setMenuName(i18nMenuName);
            }
        }
    }


}
