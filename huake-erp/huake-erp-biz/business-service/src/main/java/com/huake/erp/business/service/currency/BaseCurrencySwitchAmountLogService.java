package com.huake.erp.business.service.currency;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BaseCurrencySwitchAmountLogMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 本位币切换重算明细服务类（GGXM-2285）。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencySwitchAmountLogService extends ServiceImpl<BaseCurrencySwitchAmountLogMapper, BizBaseCurrencySwitchAmountLog> {

    /**
     * 新切换开始前核验恢复载荷列，避免金额已改写后才暴露审计表未升级。
     *
     * @param batch 切换批次
     * @throws ServiceException 审计表结构不支持完整恢复
     */
    public void validateRecoverySchema(BizBaseCurrencySwitchBatch batch) {
        try {
            list(Wrappers.<BizBaseCurrencySwitchAmountLog>lambdaQuery()
                    .select(BizBaseCurrencySwitchAmountLog::getOldPayload, BizBaseCurrencySwitchAmountLog::getNewPayload)
                    .eq(BizBaseCurrencySwitchAmountLog::getBatchId, batch.getId())
                    .eq(BizBaseCurrencySwitchAmountLog::getTenantId, batch.getTenantId())
                    .eq(BizBaseCurrencySwitchAmountLog::getOrgId, batch.getOrgId())
                    .last("LIMIT 0"));
            log.debug("本位币审计恢复载荷列核验通过，batchId = {}", batch.getId());
        } catch (BadSqlGrammarException e) {
            log.warn("本位币审计表结构未就绪，拒绝新切换，batchId = {}，请部署 temp-currency-setting-ddl.sql", batch.getId());
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_AUDIT_SCHEMA_NOT_READY);
        }
    }

    /**
     * 恢复先读旧版数值列，仅载荷审计要求读取原 JSON，兼容升级前已失败的纯数值批次。
     *
     * @param batch 待恢复批次
     * @return 恢复审计；载荷字段缺失或查询失败时直接中止恢复
     */
    public List<BizBaseCurrencySwitchAmountLog> listForRecovery(BizBaseCurrencySwitchBatch batch) {
        log.debug("本位币恢复审计读取开始，batchId = {}", batch.getId());
        // 1. 按批次读取旧版数值审计并核验完整归属。
        List<BizBaseCurrencySwitchAmountLog> logs = list(Wrappers.<BizBaseCurrencySwitchAmountLog>lambdaQuery()
                .select(BizBaseCurrencySwitchAmountLog::getId, BizBaseCurrencySwitchAmountLog::getBatchId,
                        BizBaseCurrencySwitchAmountLog::getTenantId, BizBaseCurrencySwitchAmountLog::getOrgId,
                        BizBaseCurrencySwitchAmountLog::getTableName, BizBaseCurrencySwitchAmountLog::getColumnName,
                        BizBaseCurrencySwitchAmountLog::getRowId, BizBaseCurrencySwitchAmountLog::getOldAmount,
                        BizBaseCurrencySwitchAmountLog::getNewAmount, BizBaseCurrencySwitchAmountLog::getBizDate,
                        BizBaseCurrencySwitchAmountLog::getRateUsed, BizBaseCurrencySwitchAmountLog::getRecalcTime)
                .eq(BizBaseCurrencySwitchAmountLog::getBatchId, batch.getId()));
        // 按批次读全审计后校验归属，不能用范围过滤静默漏掉异常审计并误判已恢复。
        if (logs.stream().anyMatch(item -> !Objects.equals(item.getTenantId(), batch.getTenantId())
                || !Objects.equals(item.getOrgId(), batch.getOrgId()))) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_ORG_UNRESOLVED);
        }
        // 2. 载荷审计必须补读原文，缺列或缺快照时仍拒绝恢复。
        if (logs.stream().anyMatch(item -> "result_payload".equals(item.getColumnName())
                || "sys_param_setting".equals(item.getTableName()))) {
            return list(Wrappers.<BizBaseCurrencySwitchAmountLog>lambdaQuery()
                    .eq(BizBaseCurrencySwitchAmountLog::getBatchId, batch.getId())
                    .eq(BizBaseCurrencySwitchAmountLog::getTenantId, batch.getTenantId())
                    .eq(BizBaseCurrencySwitchAmountLog::getOrgId, batch.getOrgId()));
        }
        log.info("本位币恢复读取数值审计，batchId = {}, rows = {}", batch.getId(), logs.size());
        return logs;
    }
}
