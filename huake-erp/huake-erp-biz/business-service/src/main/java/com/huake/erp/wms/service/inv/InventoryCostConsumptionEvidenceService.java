package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerConsumption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 统一读取在线真实层变化与已核实的迁移消费差量，供逆向业务使用。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryCostConsumptionEvidenceService {
    private final MigrationDigestService digestService;

    /**
     * 证据字段名；历史差量不得写成带虚构版本的 layerChanges。
     */
    public static final String PROOF_FIELD = "historicalLayerConsumption";

    /**
     * 读取原消费预算。实际写层必须另查当前余额和真实版本执行 CAS。
     *
     * @param settlement 原有效FIFO出库结转
     * @return 按原消费顺序排列的唯一层消费预算
     */
    public List<InventoryCostLayerConsumption> read(WmsInventoryCostSettlement settlement) {
        // 1. 优先读取在线真实前后值；迁移记录须通过独立消费证明校验。
        JSONObject payload = JSON.parseObject(settlement.getResultPayload());
        if (payload == null) {
            throw invalid();
        }
        JSONArray changes = payload.getJSONArray("layerChanges");
        List<InventoryCostLayerConsumption> values = new ArrayList<>();
        if (changes != null && !changes.isEmpty()) {
            for (JSONObject change : changes.toJavaList(JSONObject.class)) {
                if (List.of("oldQuantity", "newQuantity", "oldAmount", "newAmount").stream()
                        .anyMatch(field -> change.getBigDecimal(field) == null)) {
                    throw invalid();
                }
                values.add(new InventoryCostLayerConsumption(change.getLong("layerId"),
                        change.getBigDecimal("oldQuantity").subtract(change.getBigDecimal("newQuantity")),
                        change.getBigDecimal("oldAmount").subtract(change.getBigDecimal("newAmount"))));
            }
        } else {
            JSONObject proof = payload.getJSONObject(PROOF_FIELD);
            validateProof(settlement, payload, proof);
            for (JSONObject row : proof.getJSONArray("consumptions").toJavaList(JSONObject.class)) {
                values.add(new InventoryCostLayerConsumption(row.getLong("layerId"),
                        row.getBigDecimal("quantity"), row.getBigDecimal("amount")));
            }
            validateValues(settlement, values);
            BigDecimal amount = values.stream().map(InventoryCostLayerConsumption::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (amount.compareTo(proof.getBigDecimal("consumedAmount")) != 0) {
                throw invalid();
            }
        }
        // 2. 统一校验源层唯一及数量守恒，当前数据库版本不属于历史消费预算。
        validateValues(settlement, values);
        log.debug("读取原FIFO消费预算 settlementId={} layerCount={}", settlement.getId(), values.size());
        return values;
    }

    private void validateProof(WmsInventoryCostSettlement settlement, JSONObject payload, JSONObject proof) {
        if (proof == null || !Boolean.TRUE.equals(payload.getBoolean("migration"))
                || !Objects.equals(proof.getInteger("schemaVersion"), 1)
                || !Objects.equals(proof.getLong("settlementId"), settlement.getId())
                || !Objects.equals(proof.getLong("replayBatchId"), settlement.getReplayBatchId())
                || !Objects.equals(proof.getLong("tenantId"), settlement.getTenantId())
                || !Objects.equals(proof.getLong("orgId"), settlement.getOrgId())
                || !Objects.equals(proof.getLong("movementId"), settlement.getWmsInventoryMovementId())
                || !Objects.equals(proof.getLong("movementDetailId"), settlement.getWmsInventoryMovementDetailId())
                || !Objects.equals(proof.getLong("pdId"), settlement.getPdId())
                || !Objects.equals(proof.getLong("skuPdId"), settlement.getSkuPdId())
                || !Objects.equals(proof.getInteger("warehouseType"), settlement.getWarehouseType())
                || !Objects.equals(proof.getInteger("costScopeType"), settlement.getCostScopeType())
                || !Objects.equals(proof.getInteger("orderType"), settlement.getRelatedOrderType())
                || !Objects.equals(proof.getLong("orderId"), settlement.getRelatedOrderId())
                || !Objects.equals(proof.getLong("orderLineId"), settlement.getRelatedOrderLineId())
                || !Objects.equals(proof.getString("factKey"), settlement.getCostFactKey())
                || !JHLongUtil.isNotNullOrZero(proof.getLong("fragmentId"))
                || proof.getString("sourceResultDigest") == null
                || !proof.getString("sourceResultDigest").matches("[0-9a-fA-F]{64}")
                || proof.getBigDecimal("recordedAmount") == null
                || proof.getBigDecimal("consumedAmount") == null
                || proof.getJSONArray("consumptions") == null
                || proof.getBigDecimal("recordedAmount").compareTo(settlement.getInventoryCostAmount()) != 0) {
            throw invalid();
        }
        JSONObject unsigned = new JSONObject(proof);
        unsigned.remove("proofDigest");
        JSONObject sourcePayload = new JSONObject(payload);
        sourcePayload.remove(PROOF_FIELD);
        if (!Objects.equals(proof.getString("proofDigest"), digestService.digest(unsigned))
                || !Objects.equals(proof.getString("sourcePayloadDigest"), digestService.digest(sourcePayload))) {
            throw invalid();
        }
    }

    private void validateValues(WmsInventoryCostSettlement settlement, List<InventoryCostLayerConsumption> values) {
        if (values.isEmpty() || values.stream().anyMatch(row -> !JHLongUtil.isNotNullOrZero(row.layerId())
                || row.quantity() == null || row.quantity().signum() <= 0
                || row.amount() == null || row.amount().signum() < 0)
                || values.stream().map(InventoryCostLayerConsumption::layerId).distinct().count() != values.size()
                || settlement.getQuantity() == null || values.stream().map(InventoryCostLayerConsumption::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(settlement.getQuantity()) != 0) {
            throw invalid();
        }
    }

    private ServiceException invalid() {
        return new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
    }
}
