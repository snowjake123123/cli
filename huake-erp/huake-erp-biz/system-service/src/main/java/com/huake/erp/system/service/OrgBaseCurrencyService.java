package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.SysParamCachePrefix;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.vo.resp.OrgBaseCurrencyCandidateVo;
import com.huake.erp.system.vo.resp.OrgBaseCurrencyStateVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 组织本位币配置服务（GGXM-2285 R-01～R-04）。
 * 提供本位币读取、候选币别查询与配置状态查询；本位币变更统一由切换计划执行完成后落位。
 * 币别值统一使用英文简称（与汇率表 key、m_base_data.en_name 直连）。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Service
@Slf4j
public class OrgBaseCurrencyService {

    /**
     * 币别主数据类型。
     */
    private static final String BASE_DATA_TYPE_CURRENCY = "CURRENCY";

    /**
     * 候选汇率可用性回看天数（今日无收盘价时回看近 7 日，与既有汇率回退口径一致）。
     */
    private static final int RECENT_RATE_DAYS = 7;

    @Resource
    private SysParamSettingMapper sysParamSettingMapper;
    @Resource
    private OrgBaseCurrencyLockService orgBaseCurrencyLockService;
    @Resource
    private MBaseDataService mBaseDataService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;

    /**
     * 查询指定组织的本位币英文简称。
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 本位币英文简称，参数行缺失时返回 CNY
     */
    public String getOrgBaseCurrency(Long orgId, Long tenantId) {
        String value = sysParamSettingMapper.getPureParamValue(
                SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey(), orgId, tenantId);
        return StringUtils.isBlank(value) ? SupportCurrencyEnum.CNY.getCurrencyNameEn() : value;
    }

    /**
     * 按英文简称查询内置币别主数据（供切换批次记录币别 id 使用）。
     *
     * @param currencyEn 币别英文简称
     * @return 币别主数据，缺失返回 null
     */
    public MBaseData findCurrencyData(String currencyEn) {
        List<MBaseData> currencies = listEnabledCurrencies();
        return currencies.stream()
                .filter(data -> currencyEn.equalsIgnoreCase(data.getEnName()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 查询指定组织本位币对应的币别主数据行（供需要 currencyId 的写入方使用）。
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 本位币主数据行，主数据缺失时返回 null
     */
    public MBaseData getBaseCurrencyData(Long orgId, Long tenantId) {
        String baseCurrency = getOrgBaseCurrency(orgId, tenantId);
        List<MBaseData> currencyList = mBaseDataService.list(new LambdaQueryWrapper<MBaseData>()
                .eq(MBaseData::getBaseDataType, BASE_DATA_TYPE_CURRENCY)
                .eq(MBaseData::getEnName, baseCurrency)
                .eq(MBaseData::getIsBuildIn, Boolean.TRUE));
        return CollUtil.getFirst(currencyList);
    }

    /**
     * 查询当前登录组织的本位币英文简称。
     *
     * @return 本位币英文简称
     */
    public String getCurrentOrgBaseCurrency() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return getOrgBaseCurrency(user.getOrgId(), user.getTenantId());
    }

    /**
     * 查询本位币候选币别（内置启用 + 系统支持 + 汇率可用，含当前本位币）。
     *
     * @return 候选币别列表
     */
    public List<OrgBaseCurrencyCandidateVo> listCandidateCurrencies() {
        log.info("query org base currency candidates");
        // 1. 查询内置启用的币别主数据
        List<MBaseData> currencyList = listEnabledCurrencies();
        if (CollUtil.isEmpty(currencyList)) {
            return Collections.emptyList();
        }
        // 2. 过滤系统支持与汇率可用（CNY 恒可用）
        Set<String> rateAvailableSet = queryRateAvailableCurrencySet();
        List<OrgBaseCurrencyCandidateVo> result = new ArrayList<>();
        for (MBaseData currency : currencyList) {
            String enName = currency.getEnName();
            if (!SupportCurrencyEnum.checkValueWithEn(enName) || !isRateAvailable(enName, rateAvailableSet)) {
                continue;
            }
            OrgBaseCurrencyCandidateVo candidate = new OrgBaseCurrencyCandidateVo();
            candidate.setEnName(enName);
            candidate.setCnName(currency.getCnName());
            candidate.setCurrencySymbol(currency.getCurrencySymbol());
            result.add(candidate);
        }
        log.info("query org base currency candidates done, size = {}", result.size());
        return result;
    }

    /**
     * 校验币别可被设置为本位币（R-02），不满足时抛出本位币专用错误码。
     * 校验项：币别主数据存在且启用、系统支持、实时汇率可用。
     *
     * @param currencyEnName 目标本位币英文简称
     */
    public void assertCurrencySelectable(String currencyEnName) {
        log.info("assert org base currency selectable, currencyEnName = {}", currencyEnName);
        // 1. 币别主数据存在、启用且在系统支持范围内
        List<MBaseData> currencyList = mBaseDataService.list(new LambdaQueryWrapper<MBaseData>()
                .eq(MBaseData::getBaseDataType, BASE_DATA_TYPE_CURRENCY)
                .eq(MBaseData::getEnName, currencyEnName)
                .eq(MBaseData::getIsBuildIn, Boolean.TRUE));
        MBaseData currency = CollUtil.getFirst(currencyList);
        boolean supported = Objects.nonNull(currency)
                && Integer.valueOf(EnableDisableEnum.ENABLE.getValue()).equals(currency.getStatus())
                && SupportCurrencyEnum.checkValueWithEn(currencyEnName);
        if (!supported) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_NOT_SUPPORTED);
        }
        // 2. 实时汇率可用
        if (!isRateAvailable(currencyEnName, queryRateAvailableCurrencySet())) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_RATE_UNAVAILABLE);
        }
        log.info("assert org base currency selectable passed, currencyEn = {}", currencyEnName);
    }

    /**
     * 查询当前组织本位币配置状态（当前本位币 + 中文名 + 切换执行窗口冻结状态）。
     *
     * @return 配置状态
     */
    public OrgBaseCurrencyStateVo getBaseCurrencyWithLockState() {
        SecurityUserInfo user = SecurityUtil.getUser();
        OrgBaseCurrencyStateVo stateVo = new OrgBaseCurrencyStateVo();
        // 1. 当前本位币与中文名
        String currentCurrency = getOrgBaseCurrency(user.getOrgId(), user.getTenantId());
        stateVo.setCurrentCurrency(currentCurrency);
        stateVo.setCurrencyName(resolveCurrencyCnName(currentCurrency));
        // 2. 切换执行窗口冻结状态（执行中/恢复中批次存在即冻结）
        boolean frozen = orgBaseCurrencyLockService.isFrozen(user.getOrgId(), user.getTenantId());
        stateVo.setFrozen(frozen);
        if (frozen) {
            stateVo.setFrozenReason(AdminErrorCode.ORG_BASE_CURRENCY_LOCKED.getMessage());
        }
        return stateVo;
    }

    /**
     * 本位币切换落位：在调用方持有组织锁及落位事务内补齐或更新参数，读回确认后失效缓存。
     * 参数缺行、写入失败或重复配置不得被当作切换成功。
     *
     * @param orgId       组织id
     * @param tenantId    租户id
     * @param newCurrency 新本位币英文简称
     * @throws ServiceException 参数重复、写入行数异常或读回值不一致
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void switchBaseCurrency(Long orgId, Long tenantId, String newCurrency) {
        log.info("本位币切换落位，orgId = {}, tenantId = {}, newCurrency = {}", orgId, tenantId, newCurrency);
        // 1. 默认 CNY 不代表参数行存在，必须读取真实配置并拒绝重复行。
        List<SysParamSetting> settings = sysParamSettingMapper.selectOrgBaseCurrencySettings(orgId, tenantId);
        if (settings.size() > 1) {
            log.error("本位币参数存在重复行，orgId = {}, tenantId = {}", orgId, tenantId);
            throw new ServiceException(CommonErrorCode.SQL_ERROR);
        }
        // 2. 新增显式携带组织和租户，兼容无登录会话的后台任务；主键沿用 MyBatis-Plus 自动分配。
        if (settings.isEmpty()) {
            SysParamSetting setting = new SysParamSetting();
            setting.setOrgId(orgId);
            setting.setTenantId(tenantId);
            setting.setParamKey(SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey());
            setting.setParamValue(newCurrency);
            if (sysParamSettingMapper.insert(setting) != 1) {
                log.error("本位币参数新增行数异常，orgId = {}, tenantId = {}", orgId, tenantId);
                throw new ServiceException(CommonErrorCode.SQL_ERROR);
            }
        } else if (!Objects.equals(newCurrency, settings.get(0).getParamValue())) {
            if (sysParamSettingMapper.updateOrgBaseCurrencyValue(orgId, tenantId, newCurrency) != 1) {
                log.error("本位币参数更新行数异常，orgId = {}, tenantId = {}", orgId, tenantId);
                throw new ServiceException(CommonErrorCode.SQL_ERROR);
            }
        }
        // 3. 同事务读回真实行，确认唯一且币别正确后，调用方才能提交批次完成状态。
        List<SysParamSetting> savedSettings = sysParamSettingMapper.selectOrgBaseCurrencySettings(orgId, tenantId);
        if (savedSettings.size() != 1 || !Objects.equals(newCurrency, savedSettings.get(0).getParamValue())) {
            log.error("本位币参数落位读回校验失败，orgId = {}, tenantId = {}", orgId, tenantId);
            throw new ServiceException(CommonErrorCode.SQL_ERROR);
        }
        RedisUtil.hashDelByKeyAndHashKey(SysParamCachePrefix.buildSysParamKey(tenantId, orgId),
                SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey());
        log.info("本位币切换落位完成，orgId = {}, tenantId = {}, newCurrency = {}", orgId, tenantId, newCurrency);
    }

    /**
     * 查询内置启用的币别主数据。
     */
    private List<MBaseData> listEnabledCurrencies() {
        return mBaseDataService.list(new LambdaQueryWrapper<MBaseData>()
                .eq(MBaseData::getBaseDataType, BASE_DATA_TYPE_CURRENCY)
                .eq(MBaseData::getStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(MBaseData::getIsBuildIn, Boolean.TRUE));
    }

    /**
     * 判断币别汇率是否可用（CNY 为本位换算基准，恒可用）。
     */
    private boolean isRateAvailable(String currencyEnName, Set<String> rateAvailableSet) {
        return SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(currencyEnName)
                || rateAvailableSet.contains(currencyEnName);
    }

    /**
     * 查询当前有可用汇率的币别集合：今日实时收盘价非空，缺失的币别回看近 7 日任一日有收盘价即视为可用。
     */
    private Set<String> queryRateAvailableCurrencySet() {
        Map<String, BigDecimal> rateMap = sysExchangeRateService.getRateMap();
        if (CollUtil.isEmpty(rateMap)) {
            rateMap = sysExchangeRateService.getRateMap(true);
        }
        Set<String> availableSet = new HashSet<>(rateMap.keySet());
        // 今日无汇率的受支持币别回看近 7 日（键格式: 币别-yyyy-MM-dd）
        Set<String> missingSet = Arrays.stream(SupportCurrencyEnum.values())
                .map(SupportCurrencyEnum::getCurrencyNameEn)
                .filter(enName -> !availableSet.contains(enName))
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(missingSet)) {
            Set<String> recentDays = buildRecentDaySet();
            Map<String, BigDecimal> recentRateMap = sysExchangeRateService.listBySubmitDateAndCurrency(recentDays, missingSet);
            recentRateMap.keySet().forEach(key -> availableSet.add(key.substring(0, key.indexOf('-'))));
        }
        return availableSet;
    }

    /**
     * 构建近 7 日日期串集合（yyyy-MM-dd，含今日）。
     */
    private Set<String> buildRecentDaySet() {
        Set<String> days = new HashSet<>();
        Date today = new Date();
        for (int offset = 0; offset < RECENT_RATE_DAYS; offset++) {
            days.add(DateUtil.formatDate(DateUtil.offsetDay(today, -offset)));
        }
        return days;
    }

    /**
     * 解析币别中文名称（主数据缺失时回落英文简称）。
     */
    private String resolveCurrencyCnName(String currencyEnName) {
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(currencyEnName)) {
            return SupportCurrencyEnum.CNY.getCurrencyNameCn();
        }
        List<MBaseData> currencyList = mBaseDataService.list(new LambdaQueryWrapper<MBaseData>()
                .eq(MBaseData::getBaseDataType, BASE_DATA_TYPE_CURRENCY)
                .eq(MBaseData::getEnName, currencyEnName)
                .eq(MBaseData::getIsBuildIn, Boolean.TRUE));
        MBaseData currency = CollUtil.getFirst(currencyList);
        return Objects.nonNull(currency) ? currency.getCnName() : currencyEnName;
    }
}
