package com.huake.erp.business.service.currency;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.dao.BaseCurrencyRecalcMapper;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.WmsInventoryCostPoolService;
import com.huake.erp.wms.service.inv.WmsInventoryCostSettlementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 本位币切换重算执行器（GGXM-2285，TDD 7.3/7.4）。
 *
 * <p>逐表 keyset 分页读取本位金额行，按行业务日期取两跳交叉汇率
 * （旧本位→CNY ÷ 新本位→CNY）换算并批量回写；每批以事务同步落重算明细
 * （审计 + 失败恢复双用途）。换币重述既有结转金额，保留库存事实及版本关系，
 * 不以跨币数值差生成业务调整；随后对齐成本池、重判采购订单付款状态并同步币别标识。</p>
 *
 * <p>完成落位前失败按审计恢复旧金额；完成提交后仅重试解冻，不再恢复金额。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencyRecalcExecutor {

    /**
     * keyset 分页页大小（单页一个事务：读-算-写明细-批量回写）。
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 库存成本专用处理的小数位数；通用重算按表配置匹配实际金额列精度。
     */
    private static final int AMOUNT_SCALE = 6;

    /**
     * 成本层状态：剩余。
     */
    private static final int LAYER_STATUS_ACTIVE = 0;

    /**
     * 采购订单关联类型（BizSourceBillTypeEnum.PURCHASE_ORDER）。
     */
    private static final String TABLE_PURCHASE_ORDER_BASE = "biz_purchase_order_base";

    @Resource
    private BaseCurrencyRecalcMapper recalcMapper;
    @Resource
    private BaseCurrencySwitchBatchMapper batchMapper;
    @Resource
    private BaseCurrencySwitchAmountLogService amountLogService;
    @Resource
    private BaseCurrencyRecalcWriter recalcWriter;
    @Resource
    private BaseCurrencyCostPayloadService costPayloadService;
    @Resource
    private BaseCurrencyReturnEntryCostService returnEntryCostService;
    @Resource
    private BaseCurrencySaleThresholdService saleThresholdService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private WmsInventoryCostPoolService costPoolService;
    @Resource
    private WmsInventoryCostSettlementService settlementService;
    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;
    @Resource
    private BaseCurrencyFreezeService freezeService;

    /**
     * 执行切换：逐表重算 + 专用处理 + 完成校验 + 落位。失败自动恢复。
     *
     * @param batch 切换批次（status=2，已冻结）
     */
    public void execute(BizBaseCurrencySwitchBatch batch) {
        // 1. 冻结组织后按批重算，失败时依据持久化状态决定是否恢复。
        freezeService.markFrozen(batch.getOrgId(), batch.getId());
        // 批次级汇率缓存：各表业务日期集高度重叠，跨表共享避免重复查牌价（切换窗口牌价不变）
        Map<String, CrossRateDetail> crossRateCache = new HashMap<>();
        try {
            long totalUpdated = 0L;
            long fallbackTotal = 0L;
            for (BaseCurrencyRecalcTable cfg : BaseCurrencyRecalcTables.all()) {
                long[] result = recalcSingleTable(batch, cfg, crossRateCache);
                totalUpdated += result[0];
                fallbackTotal += result[1];
            }
            costPayloadService.verifyRestorationBudgets(batch);
            // 换币只重述原有金额，跨币数值差不构成新的库存业务结转。
            realignCostPools(batch);
            recalcPurchasePaymentStatus(batch);
            syncCurrencyColumns(batch, batch.getToCurrencyName());
            if (saleThresholdService.restate(batch, crossRateCache)) {
                saleThresholdService.clearCache(batch);
            }
            // 完成校验（R-05 抽样 + 对账）
            verify(batch, totalUpdated);
            // 2. 落位事务只提交参数与完成状态，解冻清理不参与金额恢复。
            finalizeSwitch(batch, fallbackTotal);
            log.info("本位币切换执行完成，batchId = {}, updatedRows = {}", batch.getId(), totalUpdated);
        } catch (Exception e) {
            log.error("本位币切换执行异常，核对持久化结果后处理，batchId = {}", batch.getId(), e);
            recover(batch, e.getMessage());
            return;
        }
        // 3. 已提交完成状态，仅清理冻结标记，失败由补扫重试。
        freezeService.unmarkFrozen(batch);
    }

    /**
     * 单表重算：keyset 分页逐批（读取-换算-明细-回写同事务）。
     *
     * @param batch          切换批次
     * @param cfg            表配置
     * @param crossRateCache 批次级汇率缓存（跨表共享）
     * @return [0]=更新行数 [1]=日期兜底行数
     */
    private long[] recalcSingleTable(BizBaseCurrencySwitchBatch batch, BaseCurrencyRecalcTable cfg,
                                     Map<String, CrossRateDetail> crossRateCache) {
        log.info("重算表 {} 开始，batchId = {}", cfg.getTableName(), batch.getId());
        List<BizBaseCurrencySwitchAmountLog> logBuffer = new ArrayList<>(BATCH_SIZE * 2);
        long updatedRows = 0L;
        long fallbackRows = 0L;
        Long lastId = null;
        Long lastSecondId = null;
        // 只保留跨页成本余额及原结转估值，生命周期限定本次表重算，失败恢复后不复用。
        Map<String, BaseCurrencyCostBalance> costBalances = new HashMap<>();
        while (true) {
            List<Map<String, Object>> rows = recalcMapper.selectRecalcPage(
                    cfg, batch, lastId, lastSecondId, BATCH_SIZE);
            if (CollUtil.isEmpty(rows)) {
                break;
            }
            Map<Long, Map<String, Object>> costPayloads = "wms_inventory_cost_settlement".equals(cfg.getTableName())
                    ? costPayloadService.convertPage(batch, rows, crossRateCache) : Map.of();
            if ("wms_inventory_cost_settlement".equals(cfg.getTableName())) {
                costPayloadService.restateMwamPage(batch, rows, costPayloads, crossRateCache, costBalances);
            }
            Map<Long, Map<String, Object>> returnEntryCosts = BaseCurrencyRecalcTables
                    .isReturnEntryCostTable(cfg) ? returnEntryCostService.calculatePage(batch, cfg, rows) : Map.of();
            // 按列聚合本批更新值，逐行换算
            Map<String, List<Map<String, Object>>> columnUpdates = new HashMap<>();
            for (Map<String, Object> row : rows) {
                Long rowId = toLong(row.get("row_id"));
                Long rowSecondId = toLong(row.get("row_second_id"));
                Map<String, Object> returnEntryCost = returnEntryCosts.get(rowId);
                Map<String, Object> costResult = costPayloads.get(rowId);
                // 全部金额为空且无成本快照时无需汇率，仍由本页末行推进游标。
                if (returnEntryCost == null && !costPayloads.containsKey(rowId)
                        && cfg.getAmountColumns().stream().allMatch(column -> row.get(column) == null)) {
                    continue;
                }
                Date bizDate = (Date) row.get("biz_date");
                CrossRateDetail payloadRateDetail = null;
                boolean rowUsedFallback = false;
                if (costPayloads.containsKey(rowId)) {
                    if (bizDate == null) {
                        throw new IllegalStateException("RECALC_BIZ_DATE_MISSING:" + cfg.getTableName() + ":" + rowId);
                    }
                    payloadRateDetail = resolveCrossRate(batch, bizDate, crossRateCache);
                    rowUsedFallback = isDateFallback(row, null);
                }
                for (String column : cfg.getAmountColumns()) {
                    if (returnEntryCost == null && isDerivedExchangeGain(cfg, column)) {
                        rowUsedFallback |= recalculateExchangeGain(batch, cfg, row, crossRateCache,
                                columnUpdates, logBuffer);
                        continue;
                    }
                    BigDecimal oldAmount = toBigDecimal(row.get(column));
                    BigDecimal calculationAmount = resolveCalculationAmount(cfg, row, column, oldAmount);
                    if (calculationAmount == null && returnEntryCost == null) {
                        continue;
                    }
                    Date amountDate = amountBizDate(row, column);
                    CrossRateDetail amountRateDetail = null;
                    BigDecimal newAmount;
                    if (returnEntryCost != null) {
                        // 事实完整时重建两列成本回显；否则沿用原交叉汇率换算。
                        newAmount = toBigDecimal(returnEntryCost.get(column));
                    } else {
                        amountRateDetail = requiredAmountRate(
                                batch, cfg, rowId, column, amountDate, crossRateCache);
                        rowUsedFallback |= isDateFallback(row, column);
                        newAmount = costResult != null && costResult.containsKey(column)
                                ? toBigDecimal(costResult.get(column))
                                : (BaseCurrencyRecalcTables.isSubmitRateColumn(column)
                                        ? convertOrderRate(calculationAmount, amountRateDetail, row, batch)
                                        : "current_rate".equals(column) ? convertCollectionRate(calculationAmount, amountRateDetail)
                                        : convertAmount(calculationAmount, amountRateDetail, cfg.getAmountScale()));
                    }
                    Map<String, Object> update = new HashMap<>(4);
                    update.put("rowId", rowId);
                    update.put("rowSecondId", rowSecondId);
                    update.put("value", newAmount);
                    columnUpdates.computeIfAbsent(column, k -> new ArrayList<>()).add(update);
                    BizBaseCurrencySwitchAmountLog amountLog = buildAmountLog(
                            batch, cfg.getTableName(), column, row, newAmount, amountRateDetail);
                    amountLog.setBizDate(amountDate);
                    if (returnEntryCost != null) {
                        amountLog.setBizDate((Date) returnEntryCost.get("biz_date"));
                        amountLog.setRateUsed((String) returnEntryCost.get("rate_used"));
                    }
                    if (costResult != null && costResult.containsKey(column)) {
                        amountLog.setRateUsed("COST_SOURCE_CHAIN");
                    }
                    logBuffer.add(amountLog);
                }
                if (costPayloads.containsKey(rowId)) {
                    String payload = (String) costResult.get("result_payload");
                    Map<String, Object> update = new HashMap<>();
                    update.put("rowId", rowId);
                    update.put("value", payload);
                    columnUpdates.computeIfAbsent("result_payload", k -> new ArrayList<>()).add(update);
                    BizBaseCurrencySwitchAmountLog payloadLog = buildCostPayloadLog(batch, cfg, row, payload, payloadRateDetail);
                    payloadLog.setRateUsed("COST_SOURCE_CHAIN");
                    logBuffer.add(payloadLog);
                }
                if (rowUsedFallback) {
                    fallbackRows++;
                }
                updatedRows++;
            }
            // 本批落库：明细 + 各列批量回写同一事务（跨 bean 声明式事务）
            recalcWriter.persistBatch(cfg, columnUpdates, logBuffer, batch);
            logBuffer = new ArrayList<>(BATCH_SIZE * 2);
            Map<String, Object> lastRow = rows.get(rows.size() - 1);
            lastId = toLong(lastRow.get("row_id"));
            lastSecondId = toLong(lastRow.get("row_second_id"));
            // 兜底保护：空主键行直接中止，避免死循环
            if (lastId == null) {
                throw new IllegalStateException("RECALC_NULL_ID:" + cfg.getTableName());
            }
        }
        log.info("重算表 {} 完成，updatedRows = {}", cfg.getTableName(), updatedRows);
        return new long[]{updatedRows, fallbackRows};
    }

    /**
     * 汇兑损益按两项事实日期重建；历史单边金额完整解释旧损益时沿该金额日期重述。
     */
    private boolean recalculateExchangeGain(BizBaseCurrencySwitchBatch batch, BaseCurrencyRecalcTable cfg,
                                            Map<String, Object> row, Map<String, CrossRateDetail> crossRateCache,
                                            Map<String, List<Map<String, Object>>> columnUpdates,
                                            List<BizBaseCurrencySwitchAmountLog> logBuffer) {
        BigDecimal oldGain = toBigDecimal(row.get("exchange_gain_or_loss"));
        BigDecimal settlementAmount = toBigDecimal(row.get("exchange_settlement_amount"));
        BigDecimal realIncomeAmount = toBigDecimal(row.get("real_income_amount"));
        BigDecimal newGain;
        Date gainDate;
        String rateUsed;
        boolean usedFallback;
        if (settlementAmount == null || realIncomeAmount == null) {
            if (oldGain == null) {
                return false;
            }
            // 历史单边金额不补零，只有现存金额完整解释旧损益时才沿其事实日期换算。
            boolean settlementOnly = realIncomeAmount == null && settlementAmount != null
                    && oldGain.compareTo(settlementAmount) == 0;
            boolean incomeOnly = settlementAmount == null && realIncomeAmount != null
                    && oldGain.compareTo(realIncomeAmount.negate()) == 0;
            if (!settlementOnly && !incomeOnly) {
                throw new IllegalStateException("RECALC_EXCHANGE_GAIN_SOURCE_MISSING:"
                        + cfg.getTableName() + ":" + toLong(row.get("row_id")));
            }
            String amountColumn = settlementOnly ? "exchange_settlement_amount" : "real_income_amount";
            gainDate = amountBizDate(row, amountColumn);
            CrossRateDetail rate = requiredAmountRate(
                    batch, cfg, toLong(row.get("row_id")), amountColumn, gainDate, crossRateCache);
            newGain = convertAmount(oldGain, rate, cfg.getAmountScale());
            rateUsed = JSON.toJSONString(rateSnapshot(rate));
            usedFallback = isDateFallback(row, amountColumn);
        } else {
            gainDate = amountBizDate(row, "exchange_settlement_amount");
            Date realIncomeDate = amountBizDate(row, "real_income_amount");
            CrossRateDetail settlementRate = requiredAmountRate(
                    batch, cfg, toLong(row.get("row_id")), "exchange_settlement_amount", gainDate, crossRateCache);
            CrossRateDetail realIncomeRate = requiredAmountRate(
                    batch, cfg, toLong(row.get("row_id")), "real_income_amount", realIncomeDate, crossRateCache);
            newGain = convertAmount(settlementAmount, settlementRate, cfg.getAmountScale())
                    .subtract(convertAmount(realIncomeAmount, realIncomeRate, cfg.getAmountScale()));
            rateUsed = exchangeGainRateUsed(realIncomeDate, settlementRate, realIncomeRate);
            usedFallback = isDateFallback(row, "exchange_settlement_amount")
                    || isDateFallback(row, "real_income_amount");
        }
        Long rowId = toLong(row.get("row_id"));
        Map<String, Object> update = new HashMap<>(4);
        update.put("rowId", rowId);
        update.put("value", newGain);
        columnUpdates.computeIfAbsent("exchange_gain_or_loss", k -> new ArrayList<>()).add(update);
        BizBaseCurrencySwitchAmountLog amountLog = buildAmountLog(
                batch, cfg.getTableName(), "exchange_gain_or_loss", row, newGain, null);
        amountLog.setBizDate(gainDate);
        amountLog.setRateUsed(rateUsed);
        logBuffer.add(amountLog);
        return usedFallback;
    }

    private BizBaseCurrencySwitchAmountLog buildCostPayloadLog(BizBaseCurrencySwitchBatch batch,
                                                               BaseCurrencyRecalcTable cfg,
                                                               Map<String, Object> row, String payload,
                                                               CrossRateDetail rateDetail) {
        BizBaseCurrencySwitchAmountLog snapshot = buildAmountLog(
                batch, cfg.getTableName(), "result_payload", row, null, rateDetail);
        snapshot.setOldPayload(row.get("result_payload").toString());
        snapshot.setNewPayload(payload);
        return snapshot;
    }

    /**
     * 生产利润金额首次纳入切换时，旧本位币列为空则从同一产品行的有效成本重建。
     *
     * @param cfg 重算表配置
     * @param row 当前产品行
     * @param column 重算金额列
     * @param oldAmount 已保存金额
     * @return 该列的原币金额
     */
    private BigDecimal resolveCalculationAmount(BaseCurrencyRecalcTable cfg, Map<String, Object> row,
                                                String column, BigDecimal oldAmount) {
        if (oldAmount != null || !"biz_production_order_product".equals(cfg.getTableName())
                || !"base_currency_product_amount".equals(column)) {
            return oldAmount;
        }
        BigDecimal warehouseCost = toBigDecimal(row.get("warehouse_cost"));
        if (warehouseCost != null && warehouseCost.signum() != 0) {
            return warehouseCost;
        }
        BigDecimal materialCost = toBigDecimal(row.get("material_cost"));
        BigDecimal cost = toBigDecimal(row.get("cost"));
        if (materialCost == null && cost == null) {
            return null;
        }
        return (materialCost == null ? BigDecimal.ZERO : materialCost)
                .add(cost == null ? BigDecimal.ZERO : cost);
    }

    private CrossRateDetail requiredAmountRate(BizBaseCurrencySwitchBatch batch, BaseCurrencyRecalcTable cfg,
                                               Long rowId, String column, Date bizDate,
                                               Map<String, CrossRateDetail> crossRateCache) {
        if (bizDate == null) {
            throw new IllegalStateException("RECALC_BIZ_DATE_MISSING:" + cfg.getTableName() + ":" + rowId + ":" + column);
        }
        return resolveCrossRate(batch, bizDate, crossRateCache);
    }

    private Date amountBizDate(Map<String, Object> row, String column) {
        String dateKey = "biz_date_" + column;
        return (Date) row.get(row.containsKey(dateKey) ? dateKey : "biz_date");
    }

    private boolean isDateFallback(Map<String, Object> row, String column) {
        String fallbackKey = column == null ? "date_fallback" : "date_fallback_" + column;
        Object value = row.get(row.containsKey(fallbackKey) ? fallbackKey : "date_fallback");
        return value != null && ((Number) value).intValue() > 0;
    }

    private boolean isDerivedExchangeGain(BaseCurrencyRecalcTable cfg, String column) {
        return "fms_collection_claim_relate".equals(cfg.getTableName())
                && "exchange_gain_or_loss".equals(column);
    }

    private BigDecimal convertAmount(BigDecimal amount, CrossRateDetail rateDetail, int scale) {
        return amount.multiply(rateDetail.getCrossRate()).setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 收款汇率使用完整两跳牌价换算，避免先舍入七位交叉率使同币汇率偏离1。
     */
    private BigDecimal convertCollectionRate(BigDecimal oldRate, CrossRateDetail rateDetail) {
        return oldRate.multiply(rateDetail.getFromToCny()).divide(rateDetail.getToToCny(), 10, RoundingMode.HALF_UP);
    }

    /**
     * 订单及发票复制汇率随原估值日期重述，同币返回恒等率，保持数据库六位精度。
     */
    private BigDecimal convertOrderRate(BigDecimal oldRate, CrossRateDetail rateDetail,
                                        Map<String, Object> row, BizBaseCurrencySwitchBatch batch) {
        Object sourceCurrency = row.get("rate_source_currency");
        if (oldRate.signum() <= 0 || sourceCurrency == null || sourceCurrency.toString().isBlank()) {
            throw new IllegalStateException("RECALC_ORDER_RATE_INVALID:" + row.get("row_id"));
        }
        if (batch.getToCurrencyName().equalsIgnoreCase(sourceCurrency.toString())) {
            return BigDecimal.ONE;
        }
        BigDecimal rate = oldRate.multiply(rateDetail.getFromToCny())
                .divide(rateDetail.getToToCny(), 6, RoundingMode.HALF_UP);
        if (rate.signum() <= 0) {
            throw new IllegalStateException("RECALC_ORDER_RATE_INVALID:" + row.get("row_id"));
        }
        return rate;
    }

    private String exchangeGainRateUsed(Date realIncomeDate, CrossRateDetail settlementRate,
                                        CrossRateDetail realIncomeRate) {
        return JSON.toJSONString(Map.of(
                "exchangeSettlementRate", rateSnapshot(settlementRate),
                "realIncomeDate", realIncomeDate,
                "realIncomeRate", rateSnapshot(realIncomeRate)));
    }

    private Map<String, BigDecimal> rateSnapshot(CrossRateDetail rateDetail) {
        return Map.of("fromToCny", rateDetail.getFromToCny(),
                "toToCny", rateDetail.getToToCny(), "crossRate", rateDetail.getCrossRate());
    }

    /**
     * 成本池对齐：FIFO 按剩余成本层、MWAM 按有效结转收支重建，
     * 平均成本=金额/已计数量（数量不变，口径同 WmsInvBeginPeriodService#buildPoolChange）。
     *
     * @param batch 切换批次
     */
    private void realignCostPools(BizBaseCurrencySwitchBatch batch) {
        List<Map<String, Object>> layerSums = recalcMapper.sumCostBalancesByDimension(batch.getOrgId());
        Map<String, BigDecimal> sumIndex = new HashMap<>(layerSums.size());
        for (Map<String, Object> sum : layerSums) {
            sumIndex.put(poolDimensionKey(sum), toBigDecimal(sum.get("layer_amount")));
        }
        List<WmsInventoryCostPool> pools = costPoolService.list(Wrappers.<WmsInventoryCostPool>lambdaQuery()
                .eq(WmsInventoryCostPool::getOrgId, batch.getOrgId())
                .eq(WmsInventoryCostPool::getDeleteFlag, 0));
        if (CollUtil.isEmpty(pools)) {
            return;
        }
        List<Map<String, Object>> totalUpdates = new ArrayList<>(pools.size());
        List<Map<String, Object>> averageUpdates = new ArrayList<>(pools.size());
        List<BizBaseCurrencySwitchAmountLog> logs = new ArrayList<>(pools.size() * 2);
        Date now = new Date();
        for (WmsInventoryCostPool pool : pools) {
            String key = poolDimensionKey(pool);
            BigDecimal layerAmount = sumIndex.getOrDefault(key, BigDecimal.ZERO);
            layerAmount = layerAmount.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
            if (layerAmount.signum() < 0) {
                throw new IllegalStateException("COST_POOL_BALANCE_NEGATIVE:" + pool.getId());
            }
            BigDecimal newAverage = pool.getCostedQty() == null || pool.getCostedQty().signum() == 0
                    ? BigDecimal.ZERO
                    : layerAmount.divide(pool.getCostedQty(), AMOUNT_SCALE, RoundingMode.HALF_UP);
            BigDecimal oldAmount = pool.getTotalAmount();
            BigDecimal oldAverage = pool.getAverageUnitCost();
            if (oldAmount != null && oldAmount.compareTo(layerAmount) == 0
                    && oldAverage != null && oldAverage.compareTo(newAverage) == 0) {
                continue;
            }
            totalUpdates.add(simpleUpdate(pool.getId(), layerAmount));
            averageUpdates.add(simpleUpdate(pool.getId(), newAverage));
            Map<String, Object> poolRow = new HashMap<>(4);
            poolRow.put("row_id", pool.getId());
            poolRow.put("biz_date", now);
            poolRow.put("total_amount", oldAmount);
            poolRow.put("average_unit_cost", oldAverage);
            logs.add(buildAmountLog(batch, "wms_inventory_cost_pool", "total_amount", poolRow,
                    layerAmount, null));
            // 两列同步快照，恢复时保留原始 NULL，不能由金额反推旧均价。
            logs.add(buildAmountLog(batch, "wms_inventory_cost_pool", "average_unit_cost", poolRow,
                    newAverage, null));
        }
        if (CollUtil.isEmpty(totalUpdates)) {
            return;
        }
        recalcWriter.persistPoolAlignment(totalUpdates, averageUpdates, logs, batch);
        log.info("成本池对齐完成，batchId = {}, pools = {}", batch.getId(), totalUpdates.size());
    }

    /**
     * 采购订单付款状态重判：重算明细中的采购订单按 F-10 口径
     * （订单本位金额 vs 已付款申请单申请额之和，仅 is_pur_expense=1 的本位币面额行）
     * 重判落库；订单本位金额与采购行 apply_amount 已同乘同除，比值结论与切换前一致，
     * 此处为落库复核。
     *
     * @param batch 切换批次
     */
    private void recalcPurchasePaymentStatus(BizBaseCurrencySwitchBatch batch) {
        List<Object> orderIds = amountLogService.getBaseMapper().selectObjs(
                Wrappers.<BizBaseCurrencySwitchAmountLog>query()
                        .select("distinct row_id")
                        .eq("batch_id", batch.getId())
                        .eq("table_name", TABLE_PURCHASE_ORDER_BASE));
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        List<Map<String, Object>> statusUpdates = new ArrayList<>(orderIds.size());
        for (int i = 0; i < orderIds.size(); i += BATCH_SIZE) {
            List<Long> sub = new ArrayList<>();
            for (Object id : orderIds.subList(i, Math.min(i + BATCH_SIZE, orderIds.size()))) {
                sub.add(Long.valueOf(String.valueOf(id)));
            }
            Map<Long, Map<String, Object>> aggIndex = new HashMap<>(sub.size());
            for (Map<String, Object> agg : recalcMapper.selectPurchasePaymentAgg(sub)) {
                aggIndex.put(toLong(agg.get("order_id")), agg);
            }
            for (Long orderId : sub) {
                Map<String, Object> agg = aggIndex.get(orderId);
                int status = judgePaymentStatus(agg);
                Map<String, Object> update = new HashMap<>(4);
                update.put("orderId", orderId);
                update.put("status", status);
                statusUpdates.add(update);
            }
        }
        if (CollUtil.isNotEmpty(statusUpdates)) {
            for (int i = 0; i < statusUpdates.size(); i += BATCH_SIZE) {
                recalcMapper.updatePurchaseOrderPaymentStatus(
                        statusUpdates.subList(i, Math.min(i + BATCH_SIZE, statusUpdates.size())));
            }
        }
        log.info("采购订单付款状态重判完成，batchId = {}, orders = {}", batch.getId(), statusUpdates.size());
    }

    /**
     * 同步并核对层、池、发票及统计表的币别，切换与恢复使用相同范围。
     *
     * @param batch 切换批次
     * @param currencyName 本次应写入的币别英文简称
     */
    private void syncCurrencyColumns(BizBaseCurrencySwitchBatch batch, String currencyName) {
        List<BaseCurrencyRecalcTable> configs = BaseCurrencyRecalcTables.currencyTables();
        // 零余额及金额未变化的成本池也必须同步，不能依赖金额审计行。
        recalcMapper.updateCurrencyColumns(configs, batch.getOrgId(), batch.getTenantId(), currencyName);
        List<Map<String, Object>> mismatches = recalcMapper.selectCurrencyColumnMismatches(
                configs, batch.getOrgId(), batch.getTenantId(), currencyName);
        if (CollUtil.isNotEmpty(mismatches)) {
            throw new IllegalStateException("RECALC_CURRENCY_MISMATCH:" + JSON.toJSONString(mismatches));
        }
    }

    /**
     * 完成校验（R-05）：有更新行时明细必须非空；按表配置段从重算明细随机抽 5 行
     * （同表拆段时按段内列名限定，避免误抽到其他段列名的明细），以明细记录的旧金额 ×
     * 业务日期交叉汇率重算，与库中当前值逐一比对。
     *
     * @param batch        切换批次
     * @param totalUpdated 执行器累计更新行数
     */
    private void verify(BizBaseCurrencySwitchBatch batch, long totalUpdated) {
        if (totalUpdated > 0) {
            Long logCount = amountLogService.count(Wrappers.<BizBaseCurrencySwitchAmountLog>lambdaQuery()
                    .eq(BizBaseCurrencySwitchAmountLog::getBatchId, batch.getId())
                    .ne(BizBaseCurrencySwitchAmountLog::getTableName, "wms_inventory_cost_pool"));
            if (logCount == null || logCount == 0) {
                throw new IllegalStateException("VERIFY_EMPTY_AMOUNT_LOG");
            }
        }
        int sampleLimit = 5;
        for (BaseCurrencyRecalcTable cfg : BaseCurrencyRecalcTables.all()) {
            List<BizBaseCurrencySwitchAmountLog> samples = amountLogService.list(
                    Wrappers.<BizBaseCurrencySwitchAmountLog>lambdaQuery()
                            .eq(BizBaseCurrencySwitchAmountLog::getBatchId, batch.getId())
                            .eq(BizBaseCurrencySwitchAmountLog::getTableName, cfg.getTableName())
                            .in(BizBaseCurrencySwitchAmountLog::getColumnName, cfg.getAmountColumns())
                            .last("ORDER BY RAND() LIMIT " + sampleLimit));
            if (CollUtil.isEmpty(samples)) {
                continue;
            }
            List<Long> rowIds = samples.stream().map(BizBaseCurrencySwitchAmountLog::getRowId).toList();
            Map<Long, Map<String, Object>> rowIndex = new HashMap<>(rowIds.size());
            for (Map<String, Object> row : recalcMapper.selectRowsByIds(cfg, batch.getOrgId(),
                    batch.getTenantId(), rowIds)) {
                rowIndex.put(toLong(row.get("row_id")), row);
            }
            for (BizBaseCurrencySwitchAmountLog sample : samples) {
                Map<String, Object> current = rowIndex.get(sample.getRowId());
                if (current == null) {
                    throw new IllegalStateException("VERIFY_ROW_MISSING:" + cfg.getTableName() + ":" + sample.getRowId());
                }
                BigDecimal currentAmount = toBigDecimal(current.get(sample.getColumnName()));
                BigDecimal expected = "current_rate".equals(sample.getColumnName())
                        ? toBigDecimal(sample.getNewPayload()) : sample.getNewAmount();
                if (currentAmount == null || expected == null || currentAmount.compareTo(expected) != 0) {
                    throw new IllegalStateException("VERIFY_AMOUNT_MISMATCH:" + cfg.getTableName()
                            + ":" + sample.getColumnName() + ":" + sample.getRowId());
                }
            }
        }
        log.info("完成校验抽样通过，batchId = {}", batch.getId());
    }

    /**
     * 切换落位：单事务内更新本位币参数 + 缓存失效 + 批次完成 + 摘要回写。
     *
     * @param batch         切换批次
     * @param fallbackTotal 日期兜底总行数（E-01）
     */
    private void finalizeSwitch(BizBaseCurrencySwitchBatch batch, long fallbackTotal) {
        Date now = new Date();
        recalcWriter.inTransaction(() -> {
            orgBaseCurrencyService.switchBaseCurrency(batch.getOrgId(), batch.getTenantId(),
                    batch.getToCurrencyName());
            BizBaseCurrencySwitchBatch update = new BizBaseCurrencySwitchBatch();
            update.setId(batch.getId());
            update.setStatus(3);
            update.setEndTime(now);
            update.setFallbackDateCount((int) fallbackTotal);
            update.setVerifySummary(JSON.toJSONString(Map.of("passed", true)));
            int updated = batchMapper.update(update, Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 2));
            if (updated != 1) {
                throw new IllegalStateException("RECALC_BATCH_NOT_EXECUTING:" + batch.getId());
            }
        });
    }

    /**
     * 失败恢复：按重算明细回写旧金额、回滚币别标识列、兼容清理旧调整行、重判付款状态，
     * 批次置为已恢复(5)并解冻；恢复失败置执行失败恢复中(4)并保持冻结等待人工重试。
     *
     * @param batch    切换批次
     * @param errorMsg 失败原因
     */
    public void recover(BizBaseCurrencySwitchBatch batch, String errorMsg) {
        // 提交响应丢失也可能进入恢复，必须先读库确认；核对失败不得写金额或恢复状态。
        if (!shouldRecover(batch)) {
            freezeService.unmarkFrozen(batch);
            return;
        }
        log.info("本位币切换恢复开始，batchId = {}", batch.getId());
        boolean recovered = false;
        try {
            // 先核对所有易越界表的历史审计，再开始任何恢复写入；日志组织不等于业务行组织。
            List<Map<String, Object>> invalidOwners = recalcMapper.selectInvalidRecoveryOwners(
                    BaseCurrencyRecalcTables.ownerScopedTables(), batch);
            if (CollUtil.isNotEmpty(invalidOwners)) {
                log.error("本位币恢复审计组织归属异常，拒绝回写，batchId = {}, details = {}", batch.getId(), invalidOwners);
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_ORG_UNRESOLVED);
            }
            int claimed = batchMapper.update(null, Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .set(BizBaseCurrencySwitchBatch::getStatus, 4)
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .in(BizBaseCurrencySwitchBatch::getStatus, List.of(2, 4)));
            if (claimed != 1) {
                throw new IllegalStateException("RECOVERY_BATCH_STATE_CHANGED:" + batch.getId());
            }
            List<BizBaseCurrencySwitchAmountLog> logs = amountLogService.listForRecovery(batch);
            costPayloadService.verifyRecoverySnapshots(batch, logs);
            // 1. 按表分组回写旧金额和原 JSON（复合键表先批量补齐第二主键）
            Map<String, Map<String, List<Map<String, Object>>>> tableColumnRows = new HashMap<>();
            for (BizBaseCurrencySwitchAmountLog amountLog : logs) {
                // 字符串配置需恢复 NULL 或原先缺行状态，不走数值列通用回写。
                if ("sys_param_setting".equals(amountLog.getTableName())) {
                    continue;
                }
                BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName(amountLog.getTableName());
                if (cfg == null) {
                    throw new IllegalStateException("RECOVERY_TABLE_CONFIG_MISSING:" + amountLog.getTableName());
                }
                Map<String, Object> update = new HashMap<>(4);
                update.put("rowId", amountLog.getRowId());
                Object oldValue = "current_rate".equals(amountLog.getColumnName())
                        ? toBigDecimal(amountLog.getOldPayload()) : amountLog.getOldAmount();
                update.put("value", "result_payload".equals(amountLog.getColumnName()) ? amountLog.getOldPayload() : oldValue);
                tableColumnRows
                        .computeIfAbsent(amountLog.getTableName(), k -> new HashMap<>())
                        .computeIfAbsent(amountLog.getColumnName(), k -> new ArrayList<>())
                        .add(update);
            }
            fillStoreProductRecoverySecondIds(batch, tableColumnRows.get("wms_store_product"));
            tableColumnRows.forEach((tableName, columnRows) -> {
                BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName(tableName);
                columnRows.forEach((column, rows) -> {
                    for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
                        List<Map<String, Object>> page = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
                        recalcMapper.updateAmountColumn(cfg, column, page, batch);
                        recalcWriter.verifyWrittenAmounts(cfg, Map.of(column, page), batch);
                        if ("result_payload".equals(column)) {
                            costPayloadService.verifyPersisted(batch, page);
                        }
                    }
                });
            });
            // 完整快照及两列落库值核验通过，才允许继续恢复收尾并解冻。
            verifyCostPoolRecovery(batch, tableColumnRows.get("wms_inventory_cost_pool"));
            if (saleThresholdService.recover(batch, logs)) {
                saleThresholdService.clearCache(batch);
            }
            // 2. 币别标识列回滚为旧币别
            syncCurrencyColumns(batch, batch.getFromCurrencyName());
            // 3. 兼容清理旧执行器按本批次生成的调整行，新执行器只保留换币审计。
            settlementService.remove(Wrappers.<WmsInventoryCostSettlement>lambdaQuery()
                    .eq(WmsInventoryCostSettlement::getReplayBatchId, batch.getId()));
            // 4. 付款状态按恢复后的旧金额重判
            recalcPurchasePaymentStatus(batch);
            // 5. 批次置已恢复
            BizBaseCurrencySwitchBatch update = new BizBaseCurrencySwitchBatch();
            update.setId(batch.getId());
            update.setStatus(5);
            update.setEndTime(new Date());
            update.setErrorMsg(truncateError(errorMsg));
            int finished = batchMapper.update(update, Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 4));
            if (finished != 1) {
                throw new IllegalStateException("RECOVERY_BATCH_STATE_CHANGED:" + batch.getId());
            }
            recovered = true;
            log.info("本位币切换恢复完成，batchId = {}", batch.getId());
        } catch (Exception recoverError) {
            log.error("本位币切换恢复失败，需人工介入，batchId = {}", batch.getId(), recoverError);
            BizBaseCurrencySwitchBatch update = new BizBaseCurrencySwitchBatch();
            update.setId(batch.getId());
            update.setStatus(4);
            update.setErrorMsg(truncateError(errorMsg + "; recovery: " + recoverError.getMessage()));
            batchMapper.update(update, Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .in(BizBaseCurrencySwitchBatch::getStatus, List.of(2, 4)));
        }
        // 仅恢复成功才解冻；状态 4 属冻结态（拦截器双源判定），等待人工处理后重试恢复
        if (recovered) {
            freezeService.unmarkFrozen(batch);
        }
    }

    /**
     * 核对成本池两列快照完整且已精确恢复，历史缺均价快照时保持冻结。
     *
     * @param batch 切换批次
     * @param columnRows 成本池各列恢复参数
     */
    private void verifyCostPoolRecovery(BizBaseCurrencySwitchBatch batch,
                                        Map<String, List<Map<String, Object>>> columnRows) {
        if (columnRows == null) {
            return;
        }
        BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName("wms_inventory_cost_pool");
        Map<String, Set<Long>> columnIds = new HashMap<>();
        columnRows.forEach((column, rows) -> {
            Set<Long> ids = new HashSet<>();
            rows.forEach(row -> ids.add(toLong(row.get("rowId"))));
            columnIds.put(column, ids);
        });
        Set<Long> totalIds = columnIds.get("total_amount");
        if (columnIds.size() != 2 || totalIds == null
                || !totalIds.equals(columnIds.get("average_unit_cost"))) {
            throw new IllegalStateException("RECOVERY_POOL_SNAPSHOT_INCOMPLETE:" + batch.getId());
        }
        Map<Long, Map<String, Object>> currentIndex = new HashMap<>();
        List<Map<String, Object>> currentRows = recalcMapper.selectRowsByIds(
                cfg, batch.getOrgId(), batch.getTenantId(), new ArrayList<>(totalIds));
        currentRows.forEach(row -> currentIndex.put(toLong(row.get("row_id")), row));
        columnRows.forEach((column, rows) -> rows.forEach(row -> {
            Long rowId = toLong(row.get("rowId"));
            Map<String, Object> current = currentIndex.get(rowId);
            if (current == null) {
                throw new IllegalStateException("RECOVERY_POOL_MISSING:" + rowId);
            }
            BigDecimal expected = toBigDecimal(row.get("value"));
            BigDecimal actual = toBigDecimal(current.get(column));
            if (expected == null ? actual != null : actual == null || expected.compareTo(actual) != 0) {
                throw new IllegalStateException("RECOVERY_POOL_AMOUNT_MISMATCH:" + rowId + ":" + column);
            }
        }));
        log.info("成本池恢复核验通过，batchId = {}, pools = {}", batch.getId(), totalIds.size());
    }

    /**
     * 根据数据库批次及参数判定是否允许恢复，调用方须持有组织切换锁。
     *
     * @param batch 切换批次快照
     * @return true=未完成且参数仍为旧币，false=终态只需清理冻结标记
     */
    private boolean shouldRecover(BizBaseCurrencySwitchBatch batch) {
        BizBaseCurrencySwitchBatch current = batchMapper.selectById(batch.getId());
        if (current == null || !Objects.equals(current.getOrgId(), batch.getOrgId())
                || !Objects.equals(current.getTenantId(), batch.getTenantId())
                || !Objects.equals(current.getFromCurrencyName(), batch.getFromCurrencyName())
                || !Objects.equals(current.getToCurrencyName(), batch.getToCurrencyName())) {
            throw new IllegalStateException("RECOVERY_BATCH_MISMATCH:" + batch.getId());
        }
        if (List.of(3, 5, 7).contains(current.getStatus())) {
            log.info("本位币批次已终态，跳过金额恢复，batchId = {}, status = {}", batch.getId(), current.getStatus());
            return false;
        }
        if (!List.of(2, 4).contains(current.getStatus())
                || !Objects.equals(current.getFromCurrencyName(), orgBaseCurrencyService.getOrgBaseCurrency(
                        current.getOrgId(), current.getTenantId()))) {
            throw new IllegalStateException("RECOVERY_STATE_OR_CURRENCY_MISMATCH:" + batch.getId());
        }
        return true;
    }

    /**
     * 恢复遗留库存明细时，按批次范围批量补齐审计未保存的 order_id。
     *
     * @param batch 切换批次
     * @param columnRows 各列待恢复记录
     */
    private void fillStoreProductRecoverySecondIds(BizBaseCurrencySwitchBatch batch,
                                                  Map<String, List<Map<String, Object>>> columnRows) {
        if (columnRows == null) {
            return;
        }
        BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName("wms_store_product");
        List<Long> rowIds = columnRows.values().stream().flatMap(List::stream)
                .map(row -> toLong(row.get("rowId"))).distinct().toList();
        Map<Long, Long> secondIds = new HashMap<>(rowIds.size());
        List<Map<String, Object>> currentRows = recalcMapper.selectRowsByIds(
                cfg, batch.getOrgId(), batch.getTenantId(), rowIds);
        for (Map<String, Object> current : currentRows) {
            secondIds.put(toLong(current.get("row_id")), toLong(current.get("row_second_id")));
        }
        columnRows.values().forEach(rows -> rows.forEach(row ->
                row.put("rowSecondId", secondIds.get(toLong(row.get("rowId"))))));
    }

    /**
     * 失败原因截断（error_msg 列 varchar(2000)）。
     *
     * @param errorMsg 失败原因
     * @return 截断后的原因
     */
    private String truncateError(String errorMsg) {
        if (errorMsg == null) {
            return "unknown";
        }
        return errorMsg.length() > 2000 ? errorMsg.substring(0, 2000) : errorMsg;
    }

    /**
     * 解析行业务日期的交叉汇率明细（带本表级缓存，切换期间牌价不变）。
     *
     * @param batch          切换批次
     * @param bizDate        业务日期
     * @param crossRateCache 缓存
     * @return 两跳牌价与交叉汇率（旧本位→新本位）
     */
    private CrossRateDetail resolveCrossRate(BizBaseCurrencySwitchBatch batch, Date bizDate,
                                             Map<String, CrossRateDetail> crossRateCache) {
        String key = DateUtil.formatDate(bizDate);
        return crossRateCache.computeIfAbsent(key,
                k -> sysExchangeRateService.getCrossRateDetail(batch.getFromCurrencyName(),
                        batch.getToCurrencyName(), bizDate));
    }

    /**
     * 构建重算明细行（行主键/业务日期/旧金额从行数据读取）。
     *
     * @param batch      切换批次
     * @param tableName  业务表名
     * @param columnName 金额列名
     * @param row        行数据（row_id/biz_date/旧金额列）
     * @param newAmount  新金额
     * @param rateDetail 换算汇率明细（池对齐等无汇率场景传 null）
     * @return 明细行
     */
    private BizBaseCurrencySwitchAmountLog buildAmountLog(BizBaseCurrencySwitchBatch batch, String tableName,
                                                          String columnName, Map<String, Object> row,
                                                          BigDecimal newAmount, CrossRateDetail rateDetail) {
        BizBaseCurrencySwitchAmountLog amountLog = new BizBaseCurrencySwitchAmountLog();
        amountLog.setBatchId(batch.getId());
        amountLog.setTenantId(batch.getTenantId());
        amountLog.setOrgId(batch.getOrgId());
        amountLog.setTableName(tableName);
        amountLog.setColumnName(columnName);
        amountLog.setRowId(toLong(row.get("row_id")));
        amountLog.setOldAmount("result_payload".equals(columnName) ? null : toBigDecimal(row.get(columnName)));
        amountLog.setNewAmount(newAmount);
        // 金额审计列只有六位；汇率使用已有原文列保存十位快照，核验及恢复均读取原文。
        if ("current_rate".equals(columnName)) {
            BigDecimal oldRate = toBigDecimal(row.get(columnName));
            amountLog.setOldPayload(oldRate == null ? null : oldRate.toPlainString());
            amountLog.setNewPayload(newAmount == null ? null : newAmount.toPlainString());
        }
        amountLog.setBizDate((Date) row.get("biz_date"));
        amountLog.setRateUsed(rateDetail == null ? null
                : JSON.toJSONString(Map.of("fromToCny", rateDetail.getFromToCny(),
                        "toToCny", rateDetail.getToToCny(), "crossRate", rateDetail.getCrossRate())));
        amountLog.setRecalcTime(new Date());
        return amountLog;
    }

    /**
     * 判定付款状态（与 BizPurchaseOrderService#calculatePaymentStatus 同口径）。
     *
     * @param agg 聚合行（order_amount/paid_amount），无申请记录时为 null
     * @return 1已付款 2部分付款 3未付款
     */
    private int judgePaymentStatus(Map<String, Object> agg) {
        if (agg == null) {
            return 3;
        }
        BigDecimal orderAmount = toBigDecimal(agg.get("order_amount"));
        BigDecimal paidAmount = toBigDecimal(agg.get("paid_amount"));
        if (orderAmount == null || paidAmount == null) {
            return 3;
        }
        int cmp = orderAmount.compareTo(paidAmount);
        if (cmp == 0 || cmp < 0) {
            // 相等或超额付款均为已付款
            return 1;
        }
        return 2;
    }

    /**
     * 成本池维度键（pdId:skuPdId:warehouseType:costScopeType:orderType:orderId:orderLineId:costMethod）。
     *
     * @param pool 成本池
     * @return 维度键
     */
    private String poolDimensionKey(WmsInventoryCostPool pool) {
        return Objects.toString(pool.getPdId()) + ":" + Objects.toString(pool.getSkuPdId()) + ":"
                + pool.getWarehouseType() + ":" + pool.getCostScopeType() + ":"
                + pool.getRelatedOrderType() + ":" + Objects.toString(pool.getRelatedOrderId()) + ":"
                + Objects.toString(pool.getRelatedOrderLineId()) + ":" + pool.getCostMethod();
    }

    /**
     * 成本层汇总行维度键（与成本池维度键同构）。
     *
     * @param sum 维度汇总行（GROUP BY 输出）
     * @return 维度键
     */
    private String poolDimensionKey(Map<String, Object> sum) {
        return Objects.toString(sum.get("pd_id")) + ":" + Objects.toString(sum.get("sku_pd_id")) + ":"
                + sum.get("warehouse_type") + ":" + sum.get("cost_scope_type") + ":"
                + sum.get("related_order_type") + ":" + Objects.toString(sum.get("related_order_id")) + ":"
                + Objects.toString(sum.get("related_order_line_id")) + ":" + sum.get("cost_method");
    }

    /**
     * 构建简单行更新参数。
     *
     * @param rowId 行主键
     * @param value 新值
     * @return 更新参数
     */
    private Map<String, Object> simpleUpdate(Long rowId, BigDecimal value) {
        Map<String, Object> update = new HashMap<>(4);
        update.put("rowId", rowId);
        update.put("value", value);
        return update;
    }

    /**
     * JDBC 数值转金额，兼容整数金额列并保留十进制精度。
     *
     * @param value 数据库数值
     * @return 金额；null 保持 null
     */
    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal amount) {
            return amount;
        }
        return new BigDecimal(value.toString());
    }

    /**
     * 数值空安全转 long。
     *
     * @param value 数据库数值
     * @return long 值，null 返回 null
     */
    private Long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }
}
