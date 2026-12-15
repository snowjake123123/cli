package com.huake.erp.business.service.currency;

import com.huake.erp.business.dao.BaseCurrencyRecalcMapper;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 本位币重算批落库器（GGXM-2285）。
 *
 * <p>独立于执行器的批级事务单元：单批（500 行）的重算明细与各金额列批量回写
 * 在同一声明式事务内提交，保证"审计明细与业务更新"原子一致；执行器跨 bean
 * 调用使 @Transactional 正常生效。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencyRecalcWriter {

    @Resource
    private BaseCurrencyRecalcMapper recalcMapper;
    @Resource
    private BaseCurrencySwitchBatchMapper batchMapper;
    @Resource
    private BaseCurrencySwitchAmountLogService amountLogService;
    @Resource
    private BaseCurrencyCostPayloadService costPayloadService;

    /**
     * 单批事务落库：重算明细 + 各金额列 CASE 批量回写。
     *
     * @param cfg           表配置
     * @param columnUpdates 列到行更新集合
     * @param logs          重算明细
     * @param batch         切换批次及真实组织范围
     */
    @Transactional(rollbackFor = Exception.class)
    public void persistBatch(BaseCurrencyRecalcTable cfg,
                             Map<String, List<Map<String, Object>>> columnUpdates,
                             List<BizBaseCurrencySwitchAmountLog> logs,
                             BizBaseCurrencySwitchBatch batch) {
        assertExecuting(batch);
        if (logs != null && !logs.isEmpty()) {
            if (!amountLogService.saveBatch(logs)) {
                throw new IllegalStateException("RECALC_AMOUNT_LOG_SAVE_FAILED:" + batch.getId());
            }
        }
        columnUpdates.forEach((column, updates) -> recalcMapper.updateAmountColumn(cfg, column, updates, batch));
        costPayloadService.verifyPersisted(batch, columnUpdates.get("result_payload"));
        verifyWrittenAmounts(cfg, columnUpdates, batch);
    }

    /**
     * 全量读回本页退入成本、销售目标及收付款金额和提交汇率，切换及恢复均核对实际落库值。
     *
     * @param cfg 退入成本、销售目标、收款或提交汇率配置，其他表直接返回
     * @param columnUpdates 本页预期金额，可包含恢复时的 NULL 原值
     * @param batch 切换批次及组织租户
     * @throws IllegalStateException 行缺失或金额与审计预期不符
     */
    public void verifyWrittenAmounts(BaseCurrencyRecalcTable cfg,
                                    Map<String, List<Map<String, Object>>> columnUpdates,
                                    BizBaseCurrencySwitchBatch batch) {
        if (!BaseCurrencyRecalcTables.isReturnEntryCostTable(cfg)
                && !BaseCurrencyRecalcTables.isSaleQuota(cfg) && !cfg.getAmountColumns().contains("current_rate")
                && cfg.getAmountColumns().stream().noneMatch(BaseCurrencyRecalcTables::isSubmitRateColumn)) {
            return;
        }
        // 1. 只读取本页实际写入的主键，全 NULL 页无需核对。
        List<Long> rowIds = columnUpdates.values().stream().flatMap(List::stream)
                .map(row -> ((Number) row.get("rowId")).longValue()).distinct().toList();
        if (rowIds.isEmpty()) {
            return;
        }
        log.debug("重算金额读回核对开始，batchId = {}, table = {}, rows = {}", batch.getId(), cfg.getTableName(), rowIds.size());
        Map<Long, Map<String, Object>> currentRows = recalcMapper
                .selectRowsByIds(cfg, batch.getOrgId(), batch.getTenantId(), rowIds).stream()
                .collect(Collectors.toMap(row -> ((Number) row.get("row_id")).longValue(), Function.identity()));
        // 2. 按列核对预期值，缺行及 NULL 差异均阻断落位或恢复收尾。
        columnUpdates.forEach((column, updates) -> updates.forEach(update -> {
            Long id = ((Number) update.get("rowId")).longValue();
            Map<String, Object> current = currentRows.get(id);
            BigDecimal expected = (BigDecimal) update.get("value");
            Object value = current == null ? null : current.get(column);
            BigDecimal actual = value == null ? null : new BigDecimal(value.toString());
            if (current == null || (expected == null ? actual != null : actual == null || expected.compareTo(actual) != 0)) {
                throw new IllegalStateException("RECALC_AMOUNT_WRITE_MISMATCH:" + cfg.getTableName() + ":" + id + ":" + column);
            }
        }));
        log.debug("重算金额读回核对通过，batchId = {}, table = {}", batch.getId(), cfg.getTableName());
    }

    /**
     * 成本池对齐事务落库：池明细 + 金额/均价两列批量回写。
     *
     * @param totalUpdates   池金额更新集合
     * @param averageUpdates 池均价更新集合
     * @param logs           重算明细
     * @param batch          切换批次
     */
    @Transactional(rollbackFor = Exception.class)
    public void persistPoolAlignment(List<Map<String, Object>> totalUpdates,
                                     List<Map<String, Object>> averageUpdates,
                                     List<BizBaseCurrencySwitchAmountLog> logs,
                                     BizBaseCurrencySwitchBatch batch) {
        assertExecuting(batch);
        BaseCurrencyRecalcTable poolCfg = BaseCurrencyRecalcTables.byName("wms_inventory_cost_pool");
        if (logs != null && !logs.isEmpty()) {
            amountLogService.saveBatch(logs);
        }
        recalcMapper.updateAmountColumn(poolCfg, "total_amount", totalUpdates, batch);
        recalcMapper.updateAmountColumn(poolCfg, "average_unit_cost", averageUpdates, batch);
    }

    private void assertExecuting(BizBaseCurrencySwitchBatch batch) {
        if (batchMapper.touchExecuting(batch) != 1) {
            throw new IllegalStateException("RECALC_BATCH_NOT_EXECUTING:" + batch.getId());
        }
    }

    /**
     * 切换落位事务：参数更新 + 批次完成。
     *
     * @param runnable 落位动作（由执行器组装）
     */
    @Transactional(rollbackFor = Exception.class)
    public void inTransaction(Runnable runnable) {
        runnable.run();
    }
}
