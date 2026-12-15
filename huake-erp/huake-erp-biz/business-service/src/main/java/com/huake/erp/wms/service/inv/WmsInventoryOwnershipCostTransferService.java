package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.api.dto.InventoryOwnershipChangeRespDto;
import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerChange;
import com.huake.erp.wms.service.inv.model.InventoryCostPoolChange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 销售专项库存归属转公共库存的成本转移服务。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WmsInventoryOwnershipCostTransferService {

    private static final int FIFO = 1;
    private static final int MWAM = 0;
    private static final int SPECIAL = 1;
    private static final int PUBLIC = 0;
    private static final int TRANSFER_SETTLEMENT = 6;
    private static final int COMPLETED = 2;
    private static final int SCALE = 6;
    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("yyyy-MM");

    private final WmsInventoryCostLayerService layerService;
    private final WmsInventoryCostPoolService poolService;
    private final WmsInventoryCostSettlementService settlementService;
    private final SysParamSettingService sysParamSettingService;
    private final BaseCurrencyFreezeService baseCurrencyFreezeService;

    /**
     * 按 WMS 返回的归属变化转移 ERP FIFO 和 MWAM 成本。
     *
     * @param operationId 销售变更或关闭的稳定操作号
     * @param changes WMS 归属变化
     */
    @Transactional(rollbackFor = Exception.class)
    public void settle(String operationId, List<InventoryOwnershipChangeRespDto> changes) {
        if (changes == null || changes.isEmpty()) {
            return;
        }
        // GGXM-2285：切换冻结窗口兜底（TX-164 补漏）——本方法是直接写 wms_inventory_cost_settlement
        // 且无 URL 拦截覆盖的入口；冻结期抛错由调用方（拣配后处理重试/在线流程异常）延后，
        // settle 按 operationId 幂等，冻结解除后重放收敛
        baseCurrencyFreezeService.checkNotFrozenForCurrentOrg();
        validateChanges(operationId, changes);
        // WMS 返回的 changeKey 已含完整 operationId 前缀，直接作为结转键；历史上 ERP 再拼一次前缀，
        // 长键超过 varchar(128) 造成确定性截断失败。查重同时兼容旧格式键，保证存量幂等回放不断档。
        List<String> keys = changes.stream()
                .flatMap(change -> Stream.of(change.getChangeKey(), legacyOrderKey(operationId, change.getChangeKey())))
                .toList();
        List<WmsInventoryCostSettlement> existing = settlementService.findCurrentByOrderKeys(keys);
        if (!existing.isEmpty()) {
            validateExistingSettlements(operationId, changes, existing);
            return;
        }
        List<WmsInventoryCostSettlement> settlements = new ArrayList<>();
        for (InventoryOwnershipChangeRespDto change : changes) {
            settlements.addAll(transferOne(change));
        }
        settlementService.saveDualSettlementGroups(settlements);
        log.info("专项成本转公共完成，operationId={}，changeCount={}，settlementCount={}", operationId,
                changes.size(), settlements.size());
    }

    /**
     * 历史版本结转键：operationId 与 changeKey 二次拼接。
     *
     * @param operationId 稳定操作号
     * @param changeKey WMS 归属变化键
     * @return 旧格式结转键，仅用于存量数据幂等查重
     */
    private String legacyOrderKey(String operationId, String changeKey) {
        return operationId + ":" + changeKey;
    }

    /**
     * 按WMS返回的每条入库实收明细核对库存转归数量，成本则按销售专用库存剩余各层的数量比例转出。
     */
    private List<WmsInventoryCostSettlement> transferOne(InventoryOwnershipChangeRespDto change) {
        InventoryCostDimension specialDimension = new InventoryCostDimension(change.getPdId(),
                change.getSkuPdId(), change.getWarehouseType(), SPECIAL, change.getSourceOwnerBillType(),
                change.getSourceOwnerBillId(), change.getSourceOwnerBillLineId());
        InventoryCostDimension publicDimension = new InventoryCostDimension(change.getPdId(),
                change.getSkuPdId(), change.getWarehouseType(), PUBLIC, 0, 0L, 0L);
        // 销售专用库存出库时按平均成本扣减成本层，所以当前剩余成本层不一定与原入库实收明细一一对应。
        List<WmsInventoryCostLayer> sourceLayers = layerService.listConsumableLayers(specialDimension).stream()
                .filter(layer -> sameDimension(layer, specialDimension))
                .sorted(Comparator.comparing(WmsInventoryCostLayer::getEffectiveAt)
                        .thenComparing(WmsInventoryCostLayer::getId)).toList();
        BigDecimal quantity = positive(change.getQuantity());
        List<InventoryCostLayerChange> sourceLayerChanges = transferLayers(sourceLayers, quantity);
        List<WmsInventoryCostLayer> publicLayers = new ArrayList<>();
        BigDecimal fifoAmount = BigDecimal.ZERO;
        for (int index = 0; index < sourceLayers.size(); index++) {
            WmsInventoryCostLayer source = sourceLayers.get(index);
            InventoryCostLayerChange transfer = sourceLayerChanges.get(index);
            BigDecimal moved = transfer.getOldQuantity().subtract(transfer.getNewQuantity());
            if (moved.signum() == 0) {
                continue;
            }
            BigDecimal amount = transfer.getOldAmount().subtract(transfer.getNewAmount());
            publicLayers.add(publicLayer(source, moved, amount, change.getChangeKey()));
            fifoAmount = fifoAmount.add(amount);
        }
        sourceLayerChanges.removeIf(row -> row.getOldQuantity().compareTo(row.getNewQuantity()) == 0);
        WmsInventoryCostPool specialMwam = pool(specialDimension, sourceLayers, MWAM);
        WmsInventoryCostPool specialFifo = pool(specialDimension, sourceLayers, FIFO);
        List<WmsInventoryCostPool> publicPools = poolService.findOrInitializeDualPools(publicDimension,
                sourceLayers.get(0).getCurrency());
        WmsInventoryCostPool publicMwam = findPool(publicPools, MWAM);
        WmsInventoryCostPool publicFifo = findPool(publicPools, FIFO);
        BigDecimal mwamAmount = quantity.compareTo(specialMwam.getCostedQty()) == 0 ? specialMwam.getTotalAmount()
                : quantity.multiply(specialMwam.getTotalAmount()).divide(specialMwam.getCostedQty(), SCALE, RoundingMode.HALF_UP);
        List<InventoryCostPoolChange> poolChanges = List.of(
                poolChange(specialMwam, quantity.negate(), mwamAmount.negate(), change.getChangeKey()),
                poolChange(specialFifo, quantity.negate(), fifoAmount.negate(), change.getChangeKey()),
                poolChange(publicMwam, quantity, mwamAmount, change.getChangeKey()),
                poolChange(publicFifo, quantity, fifoAmount, change.getChangeKey()));
        layerService.consumeLayersByPlan(sourceLayerChanges);
        layerService.saveReceiptLayers(publicLayers);
        poolService.changeBalances(poolChanges);
        // FIFO 与 MWAM 两条结转必须共用同一过账时间：各自 now() 的纳秒级差异会导致双账同事实校验失败
        LocalDateTime postingAt = LocalDateTime.now();
        List<WmsInventoryCostSettlement> result = List.of(
                buildSettlement(change, specialDimension, fifoAmount, FIFO, postingAt),
                buildSettlement(change, specialDimension, mwamAmount, MWAM, postingAt));
        // 成本结转单保留WMS返回的原入库实收ID，另存实际变化的成本层；不能将成本层错误标为另一入库来源。
        result.forEach(row -> row.setResultPayload(JSON.toJSONString(Map.of("ownershipChangeKey", change.getChangeKey(),
                "targetCostScopeType", PUBLIC, "quantity", quantity, "amount", row.getInventoryCostAmount(),
                "layerChanges", sourceLayerChanges))));
        return result;
    }

    /**
     * 按销售专用库存各剩余成本层数量比例转出金额；最后一层用总额减已转额，整层转出直接取该层剩余金额，保留数量和金额合计。
     */
    private List<InventoryCostLayerChange> transferLayers(List<WmsInventoryCostLayer> layers, BigDecimal quantity) {
        BigDecimal total = layers.stream().map(WmsInventoryCostLayer::getRemainingQty).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (quantity.signum() <= 0 || total.compareTo(quantity) < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        BigDecimal remaining = quantity;
        BigDecimal capacity = total;
        List<InventoryCostLayerChange> changes = new ArrayList<>();
        for (WmsInventoryCostLayer layer : layers) {
            capacity = capacity.subtract(layer.getRemainingQty());
            BigDecimal moved = quantity.multiply(layer.getRemainingQty()).divide(total, SCALE, RoundingMode.HALF_UP)
                    .max(remaining.subtract(capacity)).min(layer.getRemainingQty()).min(remaining);
            BigDecimal amount = moved.compareTo(layer.getRemainingQty()) == 0 ? layer.getRemainingAmount()
                    : layer.getRemainingAmount().multiply(moved).divide(layer.getRemainingQty(), SCALE, RoundingMode.HALF_UP);
            changes.add(layerChange(layer, moved, amount));
            remaining = remaining.subtract(moved);
        }
        return changes;
    }

    private WmsInventoryCostPool pool(InventoryCostDimension dimension,
                                      List<WmsInventoryCostLayer> layers, int method) {
        return poolService.findOrInitializeDualPools(dimension, layers.get(0).getCurrency()).stream()
                .filter(item -> Objects.equals(item.getCostMethod(), method))
                .findFirst().orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
    }

    /**
     * 构造归属转移结转单。
     *
     * @param change WMS 归属变化
     * @param dimension 专项成本维度
     * @param amount 结转金额
     * @param method 成本方法（FIFO/MWAM）
     * @param postingAt 双账共用的过账时间，由调用方一次生成
     * @return 归属转移结转单
     */
    private WmsInventoryCostSettlement buildSettlement(
            InventoryOwnershipChangeRespDto change,
            InventoryCostDimension dimension,
            BigDecimal amount,
            int method,
            LocalDateTime postingAt) {
        LocalDateTime effectiveAt = change.getEffectiveAt();
        WmsInventoryCostSettlement settlement = new WmsInventoryCostSettlement();
        settlement.setSettlementType(TRANSFER_SETTLEMENT);
        settlement.setOwnershipChangeKey(change.getChangeKey());
        settlement.setPdId(change.getPdId());
        settlement.setSkuPdId(change.getSkuPdId());
        settlement.setWarehouseType(change.getWarehouseType());
        settlement.setCostScopeType(dimension.costScopeType());
        settlement.setRelatedOrderType(dimension.relatedOrderType());
        settlement.setRelatedOrderId(dimension.relatedOrderId());
        settlement.setRelatedOrderLineId(dimension.relatedOrderLineId());
        settlement.setWmsInventoryMovementId(change.getSourceWmsInboundMovementId());
        settlement.setWmsInventoryMovementDetailId(change.getSourceWmsInboundMovementDetailId());
        settlement.setWmsOutboundInventoryDetailId(0L);
        // changeKey 已含 operationId 且全局唯一，直接作为结转键，避免二次拼接超过 varchar(128)
        settlement.setSettlementOrderKey(change.getChangeKey());
        settlement.setCostFactKey("OWNERSHIP_TRANSFER:" + change.getChangeKey());
        settlement.setInventoryFactDigest(digest(change));
        settlement.setInventoryEffectiveAt(effectiveAt);
        settlement.setInventoryRecordedAt(change.getRecordedAt());
        settlement.setCostPostingAt(postingAt);
        settlement.setAccountingPeriod(YearMonth.from(effectiveAt).format(PERIOD));
        settlement.setCostMethod(method);
        settlement.setSelectedFlag(method == selectedMethod() ? 1 : 0);
        settlement.setQuantity(change.getQuantity());
        settlement.setOriginalBusinessAmount(BigDecimal.ZERO);
        settlement.setInventoryCostAmount(amount);
        return settlement;
    }

    private WmsInventoryCostLayer publicLayer(WmsInventoryCostLayer source,
                                              BigDecimal quantity,
                                              BigDecimal amount,
                                              String changeKey) {
        WmsInventoryCostLayer target = new WmsInventoryCostLayer();
        target.setPdId(source.getPdId());
        target.setSkuPdId(source.getSkuPdId());
        target.setWarehouseType(source.getWarehouseType());
        target.setCostScopeType(PUBLIC);
        target.setRelatedOrderType(0);
        target.setRelatedOrderId(0L);
        target.setRelatedOrderLineId(0L);
        target.setSystemBatchNo(source.getSystemBatchNo());
        target.setExternalBatchNo(source.getExternalBatchNo());
        target.setSourceType(5);
        target.setSourceKey("OWNERSHIP_TRANSFER:" + changeKey + ":" + source.getId());
        target.setSourceWmsInventoryMovementId(source.getSourceWmsInventoryMovementId());
        target.setSourceWmsInventoryMovementDetailId(source.getSourceWmsInventoryMovementDetailId());
        target.setInboundBillType(source.getInboundBillType());
        target.setInboundBillId(source.getInboundBillId());
        target.setInboundBillLineId(source.getInboundBillLineId());
        target.setInboundBillCode(source.getInboundBillCode());
        target.setInboundBillCreatorId(source.getInboundBillCreatorId());
        target.setBatchSourceType(source.getBatchSourceType());
        target.setSourceEffectiveAt(source.getSourceEffectiveAt());
        target.setEffectiveAt(source.getEffectiveAt());
        target.setOriginalQty(quantity);
        target.setRemainingQty(quantity);
        target.setOriginalAmount(amount);
        target.setRemainingAmount(amount);
        target.setUnitCost(amount.divide(quantity, SCALE, RoundingMode.HALF_UP));
        target.setCurrency(source.getCurrency());
        return target;
    }

    private InventoryCostLayerChange layerChange(WmsInventoryCostLayer layer,
                                                  BigDecimal quantity,
                                                  BigDecimal amount) {
        InventoryCostLayerChange change = new InventoryCostLayerChange();
        change.setLayerId(layer.getId());
        change.setOldQuantity(layer.getRemainingQty());
        change.setOldAmount(layer.getRemainingAmount());
        change.setOldStatus(layer.getStatus());
        change.setOldVersion(Objects.requireNonNullElse(layer.getVersion(), 0L));
        change.setNewQuantity(layer.getRemainingQty().subtract(quantity));
        change.setNewAmount(layer.getRemainingAmount().subtract(amount));
        change.setNewStatus(change.getNewQuantity().signum() == 0 ? 1 : 0);
        return change;
    }

    private InventoryCostPoolChange poolChange(WmsInventoryCostPool pool,
                                                BigDecimal quantity,
                                                BigDecimal amount,
                                                String orderKey) {
        InventoryCostPoolChange change = new InventoryCostPoolChange();
        change.setPoolId(pool.getId());
        change.setOldQuantity(pool.getCostedQty());
        change.setOldAmount(pool.getTotalAmount());
        change.setOldVersion(Objects.requireNonNullElse(pool.getVersion(), 0L));
        change.setNewQuantity(pool.getCostedQty().add(quantity));
        change.setNewAmount(pool.getTotalAmount().add(amount));
        if (change.getNewQuantity().signum() < 0 || change.getNewAmount().signum() < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        change.setNewAverageCost(change.getNewQuantity().signum() == 0 ? BigDecimal.ZERO
                : change.getNewAmount().divide(change.getNewQuantity(), SCALE, RoundingMode.HALF_UP));
        change.setSettlementOrderKey(orderKey);
        return change;
    }

    private WmsInventoryCostPool findPool(List<WmsInventoryCostPool> pools, int method) {
        return pools.stream().filter(item -> Objects.equals(item.getCostMethod(), method)).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
    }

    private boolean sameDimension(WmsInventoryCostLayer layer, InventoryCostDimension dimension) {
        return Objects.equals(layer.getPdId(), dimension.pdId())
                && Objects.equals(layer.getSkuPdId(), dimension.skuPdId())
                && Objects.equals(layer.getWarehouseType(), dimension.warehouseType())
                && Objects.equals(layer.getCostScopeType(), dimension.costScopeType())
                && Objects.equals(layer.getRelatedOrderType(), dimension.relatedOrderType())
                && Objects.equals(layer.getRelatedOrderId(), dimension.relatedOrderId())
                && Objects.equals(layer.getRelatedOrderLineId(), dimension.relatedOrderLineId());
    }

    private void validateChanges(String operationId, List<InventoryOwnershipChangeRespDto> changes) {
        if (operationId == null || operationId.isBlank() || changes.stream().anyMatch(change -> change == null
                || change.getChangeKey() == null || change.getChangeKey().isBlank()
                || change.getPdId() == null || change.getSkuPdId() == null
                || change.getSourceOwnerBillType() == null || change.getSourceOwnerBillId() == null
                || change.getSourceOwnerBillLineId() == null
                || change.getWarehouseType() == null || change.getSourceWmsInboundMovementId() == null
                || change.getSourceWmsInboundMovementDetailId() == null || change.getEffectiveAt() == null
                || change.getRecordedAt() == null || positive(change.getQuantity()).signum() <= 0)
                || changes.stream().map(InventoryOwnershipChangeRespDto::getChangeKey).distinct().count()
                != changes.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private void validateExistingSettlements(
            String operationId,
            List<InventoryOwnershipChangeRespDto> changes,
            List<WmsInventoryCostSettlement> existing) {
        if (existing.size() != changes.size() * 2) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        for (InventoryOwnershipChangeRespDto change : changes) {
            String legacyKey = legacyOrderKey(operationId, change.getChangeKey());
            List<WmsInventoryCostSettlement> pair = existing.stream()
                    .filter(item -> Objects.equals(item.getSettlementOrderKey(), change.getChangeKey())
                            || Objects.equals(item.getSettlementOrderKey(), legacyKey)).toList();
            Set<Integer> methods = pair.stream().map(WmsInventoryCostSettlement::getCostMethod)
                    .collect(Collectors.toSet());
            if (pair.size() != 2 || !methods.equals(Set.of(MWAM, FIFO))
                    || pair.stream().filter(item -> Objects.equals(item.getSelectedFlag(), 1)).count() != 1
                    || pair.stream().anyMatch(item -> !matchesExistingSettlement(item, change))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
        }
    }

    private boolean matchesExistingSettlement(
            WmsInventoryCostSettlement settlement,
            InventoryOwnershipChangeRespDto change) {
        return Objects.equals(settlement.getSettlementType(), TRANSFER_SETTLEMENT)
                && Objects.equals(settlement.getOwnershipChangeKey(), change.getChangeKey())
                && Objects.equals(settlement.getCostFactKey(), "OWNERSHIP_TRANSFER:" + change.getChangeKey())
                && Objects.equals(settlement.getInventoryFactDigest(), digest(change))
                && Objects.equals(settlement.getPdId(), change.getPdId())
                && Objects.equals(settlement.getSkuPdId(), change.getSkuPdId())
                && Objects.equals(settlement.getWarehouseType(), change.getWarehouseType())
                && Objects.equals(settlement.getCostScopeType(), SPECIAL)
                && Objects.equals(settlement.getRelatedOrderType(), change.getSourceOwnerBillType())
                && Objects.equals(settlement.getRelatedOrderId(), change.getSourceOwnerBillId())
                && Objects.equals(settlement.getRelatedOrderLineId(), change.getSourceOwnerBillLineId())
                && Objects.equals(settlement.getWmsInventoryMovementId(), change.getSourceWmsInboundMovementId())
                && Objects.equals(settlement.getWmsInventoryMovementDetailId(),
                change.getSourceWmsInboundMovementDetailId())
                && Objects.equals(settlement.getInventoryEffectiveAt(), change.getEffectiveAt())
                && Objects.equals(settlement.getInventoryRecordedAt(), change.getRecordedAt())
                && Objects.equals(settlement.getStatus(), COMPLETED)
                && settlement.getInventoryCostAmount() != null
                && settlement.getInventoryCostAmount().signum() >= 0
                && settlement.getResultPayload() != null
                && !settlement.getResultPayload().isBlank()
                && sameQuantity(settlement.getQuantity(), change.getQuantity());
    }

    private boolean sameQuantity(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private int selectedMethod() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return Boolean.TRUE.equals(sysParamSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE,
                user.getOrgId())) ? FIFO : MWAM;
    }

    private String digest(InventoryOwnershipChangeRespDto change) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(
                    JSON.toJSONString(change).getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte item : bytes) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256不可用", exception);
        }
    }

    private BigDecimal positive(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity.max(BigDecimal.ZERO);
    }
}
