package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import com.huake.erp.wms.migration.dao.MigrationCostStateMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.MigrationCostStateRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ERP 历史成本池、成本层、期间和游标物化服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Service
public class MigrationCostStatePersistenceService {

    private static final int SCALE = 6;
    private static final int FIFO = 1;

    @Resource
    private MigrationCostStateMapper mapper;

    /**
     * 根据已排序成本结果一次性物化四类终态，所有批量写入处于同一 ERP 本地事务。
     *
     * @param batch    迁移批次
     * @param results  成本结果
     * @param cutoffAt 迁移切点
     */
    @Transactional(rollbackFor = Exception.class)
    public void persist(WmsMigrationBatch batch, List<MigrationCostResultDto> results,
                        java.time.LocalDateTime cutoffAt) {
        if (batch == null || results == null || results.isEmpty()) {
            return;
        }
        List<MigrationCostResultDto> ordered = results.stream()
                .sorted(Comparator.comparing(MigrationCostResultDto::getInventoryEffectiveAt)
                        .thenComparing(MigrationCostResultDto::getInventoryMovementId))
                .toList();
        Map<String, MigrationCostStateRow> pools = buildPools(ordered, batch);
        Map<String, MigrationCostStateRow> cursors = buildCursors(ordered, batch);
        Map<String, MigrationCostStateRow> periods = buildPeriods(ordered, batch, cutoffAt);
        List<MigrationCostStateRow> layers = buildLayers(ordered, batch);
        if (!pools.isEmpty()) {
            mapper.upsertPools(new ArrayList<>(pools.values()));
        }
        if (!layers.isEmpty()) {
            mapper.upsertLayers(layers);
        }
        if (!periods.isEmpty()) {
            mapper.upsertPeriods(new ArrayList<>(periods.values()));
        }
        if (!cursors.isEmpty()) {
            mapper.upsertCursors(new ArrayList<>(cursors.values()));
        }
    }

    private Map<String, MigrationCostStateRow> buildPools(List<MigrationCostResultDto> results,
                                                          WmsMigrationBatch batch) {
        Map<String, MigrationCostStateRow> values = new LinkedHashMap<>();
        for (MigrationCostResultDto result : results) {
            String key = dimension(result) + ":" + result.getCostMethod();
            MigrationCostStateRow row = values.computeIfAbsent(key, ignored -> newPool(result, batch));
            BigDecimal sign = Integer.valueOf(0).equals(result.getSettlementType())
                    ? BigDecimal.ONE : BigDecimal.ONE.negate();
            row.setQuantity(row.getQuantity().add(result.getQuantity().multiply(sign)));
            row.setAmount(row.getAmount().add(result.getInventoryCostAmount().multiply(sign)));
            row.setAverageUnitCost(row.getQuantity().signum() == 0 ? BigDecimal.ZERO
                    : row.getAmount().divide(row.getQuantity(), SCALE, RoundingMode.HALF_UP));
            row.setSourceKey(result.getSettlementOrderKey());
        }
        return values;
    }

    private Map<String, MigrationCostStateRow> buildCursors(List<MigrationCostResultDto> results,
                                                            WmsMigrationBatch batch) {
        Map<String, MigrationCostStateRow> values = new LinkedHashMap<>();
        for (MigrationCostResultDto result : results) {
            String key = dimension(result);
            MigrationCostStateRow current = values.get(key);
            if (current == null || result.getInventoryEffectiveAt().isAfter(current.getEffectiveAt())) {
                MigrationCostStateRow row = newPool(result, batch);
                row.setId(IdWorker.getId());
                row.setEffectiveAt(result.getInventoryEffectiveAt());
                row.setMovementId(result.getInventoryMovementId());
                row.setMovementDetailId(result.getInventoryMovementDetailId());
                values.put(key, row);
            }
        }
        return values;
    }

    private Map<String, MigrationCostStateRow> buildPeriods(List<MigrationCostResultDto> results,
                                                            WmsMigrationBatch batch,
                                                            java.time.LocalDateTime cutoffAt) {
        Map<String, MigrationCostStateRow> values = new LinkedHashMap<>();
        YearMonth cutoffMonth = cutoffAt == null ? null : YearMonth.from(cutoffAt);
        for (MigrationCostResultDto result : results) {
            String period = result.getAccountingPeriod();
            String periodKey = sourceTenantId(result) + ":" + sourceOrgId(result) + ":" + period;
            MigrationCostStateRow row = values.computeIfAbsent(periodKey, ignored -> {
                MigrationCostStateRow value = new MigrationCostStateRow();
                value.setId(IdWorker.getId());
                value.setAccountingPeriod(period);
                value.setOpenedAt(batch.getCreateTime());
                value.setTenantId(sourceTenantId(result));
                value.setOrgId(sourceOrgId(result));
                value.setOperatorId(batch.getOperatorId());
                value.setPeriodStatus(cutoffMonth != null && YearMonth.parse(period).isBefore(cutoffMonth) ? 2 : 0);
                value.setDefaultPostingFlag(0);
                return value;
            });
            if (cutoffMonth != null && YearMonth.parse(period).equals(cutoffMonth)) {
                row.setDefaultPostingFlag(1);
            }
        }
        return values;
    }

    private List<MigrationCostStateRow> buildLayers(List<MigrationCostResultDto> results,
                                                    WmsMigrationBatch batch) {
        Map<String, Deque<MigrationCostStateRow>> queues = new LinkedHashMap<>();
        Map<Long, MigrationCostStateRow> layersBySettlement = new LinkedHashMap<>();
        List<MigrationCostStateRow> allLayers = new ArrayList<>();
        for (MigrationCostResultDto result : results) {
            if (!Integer.valueOf(FIFO).equals(result.getCostMethod())) {
                continue;
            }
            String key = dimension(result);
            Deque<MigrationCostStateRow> queue = queues.computeIfAbsent(key, ignored -> new ArrayDeque<>());
            boolean increase = Integer.valueOf(0).equals(result.getSettlementType());
            if (increase) {
                if (result.getOriginalSettlementId() != null && result.getOriginalSettlementId() > 0) {
                    // 冲销回写按切片逐层恢复余量（TX-026）：切片携带被恢复池层的结算 ID，
                    // 原出库为 DECREASE 结果不建层，按 originalSettlementId 回查必然缺失。
                    if (result.getReversalSlices() != null && !result.getReversalSlices().isEmpty()) {
                        for (com.huake.erp.wms.api.dto.migration.MigrationCostReversalSliceDto slice
                                : result.getReversalSlices()) {
                            MigrationCostStateRow original = layersBySettlement.get(slice.getLayerSettlementId());
                            if (original == null) {
                                throw new IllegalStateException("COST_REVERSE_FIFO_LAYER_MISSING:"
                                        + result.getCostFactKey() + ":layer=" + slice.getLayerSettlementId());
                            }
                            original.setRemainingQuantity(original.getRemainingQuantity().add(slice.getQuantity()));
                            original.setRemainingAmount(original.getRemainingAmount().add(slice.getAmount()));
                            original.setLayerStatus(0);
                        }
                        continue;
                    }
                    MigrationCostStateRow original = layersBySettlement.get(result.getOriginalSettlementId());
                    if (original == null) {
                        throw new IllegalStateException("COST_REVERSE_FIFO_LAYER_MISSING:" + result.getCostFactKey());
                    }
                    original.setRemainingQuantity(original.getRemainingQuantity().add(result.getQuantity()));
                    original.setRemainingAmount(original.getRemainingAmount().add(result.getInventoryCostAmount()));
                    original.setLayerStatus(0);
                    continue;
                }
                MigrationCostStateRow layer = newPool(result, batch);
                layer.setId(IdWorker.getId());
                layer.setLayerNo("MIG-LAYER-" + result.getCostFactKey());
                layer.setSourceKey(result.getCostFactKey());
                // 成本层直接继承本条已封存入库结果的真实流水身份，不能落为默认0后再猜测来源。
                layer.setMovementId(result.getInventoryMovementId());
                layer.setMovementDetailId(result.getInventoryMovementDetailId());
                layer.setOriginalQuantity(result.getQuantity());
                layer.setRemainingQuantity(result.getQuantity());
                layer.setOriginalAmount(result.getInventoryCostAmount());
                layer.setRemainingAmount(result.getInventoryCostAmount());
                layer.setAverageUnitCost(result.getQuantity().signum() == 0 ? BigDecimal.ZERO
                        : result.getInventoryCostAmount().divide(result.getQuantity(), SCALE, RoundingMode.HALF_UP));
                layer.setLayerStatus(0);
                layer.setEffectiveAt(result.getInventoryEffectiveAt());
                queue.addLast(layer);
                layersBySettlement.put(result.getSettlementId(), layer);
                // 已消耗层也必须落库，历史成本结转需要保留完整 FIFO 来源和消耗终态。
                allLayers.add(layer);
            } else {
                BigDecimal remaining = result.getQuantity();
                while (remaining.signum() > 0 && !queue.isEmpty()) {
                    MigrationCostStateRow layer = queue.peekFirst();
                    BigDecimal used = layer.getRemainingQuantity().min(remaining);
                    BigDecimal usedAmount = layer.getRemainingAmount().multiply(used)
                            .divide(layer.getRemainingQuantity(), SCALE, RoundingMode.HALF_UP);
                    layer.setRemainingQuantity(layer.getRemainingQuantity().subtract(used));
                    layer.setRemainingAmount(layer.getRemainingAmount().subtract(usedAmount));
                    remaining = remaining.subtract(used);
                    if (layer.getRemainingQuantity().signum() == 0) {
                        layer.setLayerStatus(1);
                        queue.removeFirst();
                    }
                }
            }
        }
        return allLayers;
    }

    private MigrationCostStateRow newPool(MigrationCostResultDto result, WmsMigrationBatch batch) {
        MigrationCostStateRow row = new MigrationCostStateRow();
        row.setId(IdWorker.getId());
        row.setPdId(result.getPdId() == null ? 0L : result.getPdId());
        row.setSkuPdId(result.getSkuPdId());
        row.setWarehouseType(result.getWarehouseType() == null ? 1 : result.getWarehouseType());
        row.setCostScopeType(result.getCostScopeType() == null ? 0 : result.getCostScopeType());
        row.setRelatedOrderType(result.getRelatedOrderType() == null ? 0 : result.getRelatedOrderType());
        row.setRelatedOrderId(result.getRelatedOrderId() == null ? 0L : result.getRelatedOrderId());
        row.setRelatedOrderLineId(result.getRelatedOrderLineId() == null ? 0L : result.getRelatedOrderLineId());
        row.setCostMethod(result.getCostMethod());
        row.setQuantity(BigDecimal.ZERO);
        row.setAmount(BigDecimal.ZERO);
        row.setAverageUnitCost(BigDecimal.ZERO);
        row.setCurrency(result.getCurrency());
        row.setTenantId(sourceTenantId(result));
        row.setOrgId(sourceOrgId(result));
        row.setOperatorId(batch.getOperatorId());
        return row;
    }

    private String dimension(MigrationCostResultDto result) {
        return sourceTenantId(result) + ":" + sourceOrgId(result) + ":" + result.getSkuPdId()
                + ":" + result.getWarehouseType() + ":" + result.getCostScopeType()
                + ":" + result.getRelatedOrderType() + ":" + result.getRelatedOrderId()
                + ":" + result.getRelatedOrderLineId();
    }

    private Long sourceTenantId(MigrationCostResultDto result) {
        return sourceIdentity(result, "tenantId");
    }

    private Long sourceOrgId(MigrationCostResultDto result) {
        return sourceIdentity(result, "orgId");
    }

    private Long sourceIdentity(MigrationCostResultDto result, String field) {
        JSONObject payload = result.getResultPayload() == null ? null : JSON.parseObject(result.getResultPayload());
        Long value = payload == null ? null : payload.getLong(field);
        if (value == null || value <= 0) {
            throw new IllegalStateException("COST_RESULT_SOURCE_SCOPE_MISSING:" + result.getCostFactKey());
        }
        return value;
    }
}
