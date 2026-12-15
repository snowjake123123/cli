package com.huake.erp.business.service.currency;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.constants.SysParamCachePrefix;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 销售分类金额阈值随组织本位币重述，保留原始配置及默认值状态供精确恢复。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Slf4j
@Service
public class BaseCurrencySaleThresholdService {

    /**
     * 唯一参与换币的系统参数；其他数值、比例及数量配置不参与。
     */
    private static final String PARAM_KEY = SysParamKeyEnum.SALE_TYPE_ORDER_AMOUNT.getParamKey();

    /**
     * 审计中的配置表名，恢复时由本服务处理原始字符串及缺行状态。
     */
    private static final String TABLE_NAME = "sys_param_setting";

    @Resource
    private SysParamSettingMapper settingMapper;
    @Resource
    private BaseCurrencySwitchAmountLogService amountLogService;
    @Resource
    private SysExchangeRateService exchangeRateService;

    /**
     * 预检有效阈值及重复配置；空阈值沿用原先不按金额判定的规则。
     *
     * @param batch 切换批次及组织租户
     * @return 是否存在需要换币的金额阈值
     */
    public boolean validate(BizBaseCurrencySwitchBatch batch) {
        log.debug("销售分类阈值预检，batchId = {}", batch.getId());
        return parseAmount(effectiveValue(batch, readSetting(batch))) != null;
    }

    /**
     * 阈值与审计同事务保存；缺少组织行时显式保存已换币的系统默认值。
     *
     * @param batch 已冻结的切换批次
     * @param crossRateCache 与目标金额共用的切换开始日汇率快照缓存
     * @return 是否产生阈值审计，需要在事务提交后清理缓存
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean restate(BizBaseCurrencySwitchBatch batch, Map<String, CrossRateDetail> crossRateCache) {
        log.info("销售分类阈值重述开始，batchId = {}", batch.getId());
        // 1. 读取实际行和有效默认值，审计保留原始字符串而非反乘汇率。
        SysParamSetting original = readSetting(batch);
        BigDecimal oldAmount = parseAmount(effectiveValue(batch, original));
        if (oldAmount == null) {
            log.info("销售分类阈值为空，无需重述，batchId = {}", batch.getId());
            return false;
        }
        CrossRateDetail rate = crossRateCache.computeIfAbsent(DateUtil.formatDate(batch.getStartTime()),
                key -> exchangeRateService.getCrossRateDetail(batch.getFromCurrencyName(), batch.getToCurrencyName(), batch.getStartTime()));
        JSONObject snapshot = new JSONObject();
        snapshot.put("existed", original != null);
        snapshot.put("value", original == null ? null : original.getParamValue());
        BigDecimal newAmount = oldAmount.multiply(rate.getCrossRate()).setScale(6, RoundingMode.HALF_UP);
        String newValue = newAmount.stripTrailingZeros().toPlainString();
        // 2. 写入新值并保存原状态，缺行新增由框架分配主键。
        SysParamSetting setting = original;
        if (setting == null) {
            setting = new SysParamSetting();
            setting.setOrgId(batch.getOrgId());
            setting.setTenantId(batch.getTenantId());
            setting.setParamKey(PARAM_KEY);
            setting.setParamValue(newValue);
            if (settingMapper.insert(setting) != 1) {
                throw new IllegalStateException("SALE_THRESHOLD_INSERT_FAILED:" + batch.getId());
            }
        } else {
            writeValue(batch, setting, newValue);
        }
        BizBaseCurrencySwitchAmountLog audit = new BizBaseCurrencySwitchAmountLog();
        audit.setBatchId(batch.getId());
        audit.setOrgId(batch.getOrgId());
        audit.setTenantId(batch.getTenantId());
        audit.setTableName(TABLE_NAME);
        audit.setColumnName("param_value");
        audit.setRowId(setting.getSettingId());
        audit.setOldAmount(oldAmount);
        audit.setNewAmount(newAmount);
        audit.setOldPayload(JSON.toJSONString(snapshot, JSONWriter.Feature.WriteNulls));
        audit.setNewPayload(newValue);
        audit.setBizDate(batch.getStartTime());
        audit.setRateUsed(JSON.toJSONString(Map.of("fromToCny", rate.getFromToCny(),
                "toToCny", rate.getToToCny(), "crossRate", rate.getCrossRate())));
        audit.setRecalcTime(new Date());
        if (!amountLogService.save(audit)) {
            throw new IllegalStateException("SALE_THRESHOLD_AUDIT_FAILED:" + batch.getId());
        }
        verifySetting(batch, setting.getSettingId(), newValue);
        log.info("销售分类阈值重述完成，batchId = {}, settingId = {}", batch.getId(), setting.getSettingId());
        return true;
    }

    /**
     * 按审计恢复字符串、NULL 或缺行状态；重复恢复保持幂等。
     *
     * @param batch 待恢复的切换批次
     * @param logs 该批次完整金额审计
     * @return 是否存在阈值审计，需要在事务提交后清理缓存
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean recover(BizBaseCurrencySwitchBatch batch, List<BizBaseCurrencySwitchAmountLog> logs) {
        List<BizBaseCurrencySwitchAmountLog> audits = logs.stream()
                .filter(audit -> TABLE_NAME.equals(audit.getTableName())).toList();
        if (audits.isEmpty()) {
            return false;
        }
        // 1. 只接受本组织的唯一阈值快照，不能用配置表审计改写其他参数。
        BizBaseCurrencySwitchAmountLog audit = audits.get(0);
        if (audits.size() != 1 || !"param_value".equals(audit.getColumnName())
                || !Objects.equals(batch.getId(), audit.getBatchId())
                || !Objects.equals(batch.getOrgId(), audit.getOrgId())
                || !Objects.equals(batch.getTenantId(), audit.getTenantId()) || !JHLongUtil.isNotNullOrZero(audit.getRowId())
                || audit.getOldPayload() == null) {
            throw new IllegalStateException("SALE_THRESHOLD_SNAPSHOT_INVALID:" + batch.getId());
        }
        JSONObject snapshot = JSON.parseObject(audit.getOldPayload());
        if (snapshot == null || !(snapshot.get("existed") instanceof Boolean) || !snapshot.containsKey("value")
                || (snapshot.get("value") != null && !(snapshot.get("value") instanceof String))
                || (Boolean.FALSE.equals(snapshot.get("existed")) && snapshot.get("value") != null)) {
            throw new IllegalStateException("SALE_THRESHOLD_SNAPSHOT_MISSING:" + batch.getId());
        }
        log.info("销售分类阈值恢复开始，batchId = {}", batch.getId());
        SysParamSetting current = readSetting(batch);
        if (current != null && !Objects.equals(current.getSettingId(), audit.getRowId())) {
            throw new IllegalStateException("SALE_THRESHOLD_ROW_MISMATCH:" + batch.getId());
        }
        // 2. 原行存在则精确恢复原文，原来缺行则删除本次新增的显式配置。
        if (Boolean.TRUE.equals(snapshot.getBoolean("existed"))) {
            if (current == null) {
                throw new IllegalStateException("SALE_THRESHOLD_ROW_MISSING:" + batch.getId());
            }
            writeValue(batch, current, snapshot.getString("value"));
            verifySetting(batch, audit.getRowId(), snapshot.getString("value"));
        } else {
            if (current != null) {
                settingMapper.delete(Wrappers.<SysParamSetting>lambdaQuery()
                        .eq(SysParamSetting::getSettingId, audit.getRowId())
                        .eq(SysParamSetting::getOrgId, batch.getOrgId())
                        .eq(SysParamSetting::getTenantId, batch.getTenantId()).eq(SysParamSetting::getParamKey, PARAM_KEY));
            }
            if (readSetting(batch) != null) {
                throw new IllegalStateException("SALE_THRESHOLD_DELETE_FAILED:" + batch.getId());
            }
        }
        log.info("销售分类阈值恢复完成，batchId = {}", batch.getId());
        return true;
    }

    /**
     * 阈值数据库事务提交后清理组织参数缓存；失败时保持冻结并进入原恢复链路。
     *
     * @param batch 已提交阈值重述或恢复的批次
     */
    public void clearCache(BizBaseCurrencySwitchBatch batch) {
        RedisUtil.hashDelByKeyAndHashKey(SysParamCachePrefix.buildSysParamKey(batch.getTenantId(), batch.getOrgId()), PARAM_KEY);
        log.debug("销售分类阈值缓存已清理，batchId = {}", batch.getId());
    }

    private SysParamSetting readSetting(BizBaseCurrencySwitchBatch batch) {
        List<SysParamSetting> settings = settingMapper.selectList(Wrappers.<SysParamSetting>lambdaQuery()
                .eq(SysParamSetting::getOrgId, batch.getOrgId()).eq(SysParamSetting::getTenantId, batch.getTenantId())
                .eq(SysParamSetting::getParamKey, PARAM_KEY).last("LIMIT 2"));
        if (settings.size() > 1) {
            throw new IllegalStateException("SALE_THRESHOLD_DUPLICATE:" + batch.getId());
        }
        return settings.isEmpty() ? null : settings.get(0);
    }

    /**
     * 组织行缺失或值为 NULL 时沿用系统参数的默认值语义，空字符串不回退。
     */
    private String effectiveValue(BizBaseCurrencySwitchBatch batch, SysParamSetting setting) {
        if (setting != null && setting.getParamValue() != null) {
            return setting.getParamValue();
        }
        SysParamSetting effective = settingMapper.getByParamKeyOrgAndTenant(PARAM_KEY, batch.getOrgId(), batch.getTenantId());
        if (effective == null) {
            throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG);
        }
        return effective.getParamValue();
    }

    private BigDecimal parseAmount(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private void writeValue(BizBaseCurrencySwitchBatch batch, SysParamSetting setting, String value) {
        if (!Objects.equals(setting.getParamValue(), value)) {
            int updated = settingMapper.update(null, Wrappers.<SysParamSetting>lambdaUpdate()
                    .set(SysParamSetting::getParamValue, value).eq(SysParamSetting::getSettingId, setting.getSettingId())
                    .eq(SysParamSetting::getOrgId, batch.getOrgId()).eq(SysParamSetting::getTenantId, batch.getTenantId())
                    .eq(SysParamSetting::getParamKey, PARAM_KEY));
            if (updated != 1) {
                throw new IllegalStateException("SALE_THRESHOLD_UPDATE_FAILED:" + batch.getId());
            }
        }
    }

    private void verifySetting(BizBaseCurrencySwitchBatch batch, Long settingId, String value) {
        SysParamSetting current = readSetting(batch);
        if (current == null || !Objects.equals(current.getSettingId(), settingId) || !Objects.equals(current.getParamValue(), value)) {
            throw new IllegalStateException("SALE_THRESHOLD_WRITE_MISMATCH:" + batch.getId());
        }
    }
}
