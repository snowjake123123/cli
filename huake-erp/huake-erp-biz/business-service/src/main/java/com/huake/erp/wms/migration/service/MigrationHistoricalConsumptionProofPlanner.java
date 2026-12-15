package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.service.inv.InventoryCostConsumptionEvidenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 以原封存结果和已核实真实层建立历史消费差量证明，不伪造数据库前后状态。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationHistoricalConsumptionProofPlanner {
    private final MigrationDigestService digestService;

    /**
     * 校验当前原始量额载荷与同代唯一封存结果完全相同。
     *
     * @param snapshot 当前完整取证快照
     * @return 原结果证据，无完整证据时返回 null，交给原阻塞规则处理
     */
    public JSONObject frozenResult(JSONObject snapshot) {
        // 1. 同代原结果必须唯一，且分片原文摘要仍有效。
        JSONObject target = projectScopeCorrection(snapshot.getJSONObject("target"));
        if (target == null || snapshot.getJSONArray("frozenResults") == null) {
            return null;
        }
        List<JSONObject> candidates = snapshot.getJSONArray("frozenResults").toJavaList(JSONObject.class).stream()
                .filter(row -> Objects.equals(row.getLong("settlementId"), target.getLong("id"))
                        && Objects.equals(row.getLong("replayBatchId"), target.getLong("replayBatchId"))).toList();
        if (candidates.size() != 1 || !Boolean.TRUE.equals(candidates.get(0).getBoolean("payloadValid"))) {
            return null;
        }
        JSONObject evidence = candidates.get(0);
        JSONObject original = JSON.parseObject(evidence.getString("result"));
        if (target.containsKey("scopeCorrectionSourceDigest")
                && !Objects.equals(target.getString("scopeCorrectionSourceDigest"), original.getString("resultDigest"))) {
            return null;
        }
        // 2. 同时核对结转身份、原量额及完整载荷，追加证据不能改写冻结事实。
        for (String field : List.of("pdId", "skuPdId", "warehouseType", "costMethod", "settlementType", "quantity")) {
            if (!sameNumber(original.get(field), target.get(field))) {
                return null;
            }
        }
        if (!correctedAmountMatches(original, target)
                || !sameNumber(original.get("inventoryMovementId"), target.get("movementId"))
                || !sameNumber(original.get("inventoryMovementDetailId"), target.get("movementDetailId"))
                || !sameNumber(original.getOrDefault("relatedOrderType", 0), target.get("orderType"))
                || !sameNumber(original.getOrDefault("relatedOrderId", 0), target.get("orderId"))
                || !sameNumber(original.getOrDefault("relatedOrderLineId", 0), target.get("orderLineId"))
                || !sameNumber(original.getOrDefault("costScopeType", 0), target.get("costScopeType"))
                || !sameNumber(original.getOrDefault("originalSettlementId", 0), target.get("originalSettlementId"))
                || !sameNumber(original.get("costResultVersion"), target.get("costResultVersion"))
                || !Objects.equals(persistedOrderKey(original), target.getString("settlementOrderKey"))
                || !Objects.equals(original.getString("costFactKey"), target.getString("factKey"))) {
            return null;
        }
        JSONObject payload = JSON.parseObject(target.getString("payload"));
        payload.remove(InventoryCostConsumptionEvidenceService.PROOF_FIELD);
        payload.remove(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        JSONObject frozen = JSON.parseObject(original.getString("resultPayload"));
        return sameNumber(frozen.get("tenantId"), target.get("tenantId"))
                && sameNumber(frozen.get("orgId"), target.get("orgId"))
                && digestService.digest(payload).equals(digestService.digest(frozen))
                && Objects.equals(original.getString("resultDigest"), digestService.digestRequestCanonical(original, "resultDigest"))
                ? evidence : null;
    }

    /**
     * 范围订正使用独立第二版证明；冻结原载荷仍原样验真，不把重建消费冒充旧切片。
     */
    private JSONObject projectScopeCorrection(JSONObject target) {
        JSONObject payload = JSON.parseObject(target.getString("payload"));
        JSONObject correction = payload == null ? null : payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        if (correction == null || !Objects.equals(correction.getInteger("schemaVersion"), 2)) {
            return target;
        }
        JSONObject unsigned = new JSONObject(correction);
        unsigned.remove("correctionDigest");
        if (!Objects.equals(correction.getString("correctionDigest"), digestService.digest(unsigned))
                || !sameNumber(correction.get("settlementId"), target.get("id"))
                || !sameNumber(correction.get("algorithmAmount"), target.get("amount"))
                || correction.getString("inputDigest") == null || !correction.getString("inputDigest").matches("[0-9a-f]{64}")
                || correction.getJSONObject("originalScope") == null || correction.getJSONObject("targetScope") == null) {
            return null;
        }
        JSONObject projected = new JSONObject(target);
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            if (!sameNumber(correction.getJSONObject("targetScope").get(field), target.get(field))) {
                return null;
            }
            projected.put(field, correction.getJSONObject("originalScope").get(field));
        }
        // 原金额和原载荷由后续唯一冻结结果再次证明，原结果摘要一并绑定。
        projected.put("amount", correction.get("originalAmount"));
        payload.remove(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        payload.remove(InventoryCostConsumptionEvidenceService.PROOF_FIELD);
        projected.put("payload", payload.toJSONString());
        projected.put("scopeCorrectionSourceDigest", correction.get("sourceResultDigest"));
        return projected;
    }

    /**
     * 建立或幂等核验消费证明；调用方已完成各原切片、冻结事实和真实层的严格来源校验。
     *
     * @param snapshot 原快照
     * @param consumptions 已核实的真实层消费差量
     * @param operatorId 操作人
     * @param plan 原子补修计划
     */
    public void plan(JSONObject snapshot, List<JSONObject> consumptions, Long operatorId, MigrationCostRepairPlan plan) {
        // 1. 只接受已完整证明来源的原消费差量。
        JSONObject target = snapshot.getJSONObject("target");
        JSONObject frozen = frozenResult(snapshot);
        if (frozen == null || !plan.getIssues().isEmpty() || !plan.getLayerSourceUpdates().isEmpty()) {
            throw new IllegalArgumentException("HISTORICAL_COST_PROGRAM_CONSTRAINT");
        }
        BigDecimal quantity = consumptions.stream().map(row -> row.getBigDecimal("quantity"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (quantity.compareTo(target.getBigDecimal("quantity")) != 0) {
            throw new IllegalArgumentException("HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH");
        }
        JSONObject original = JSON.parseObject(frozen.getString("result"));
        // 2. 保存消费与记账双金额，使用原版本和载荷执行后续原子更新。
        JSONObject proof = new JSONObject();
        proof.put("schemaVersion", 1);
        for (String field : List.of("tenantId", "orgId", "replayBatchId", "factKey", "movementId", "movementDetailId")) {
            proof.put(field, target.get(field));
        }
        for (String field : List.of("pdId", "skuPdId", "warehouseType", "costScopeType", "orderType", "orderId", "orderLineId")) {
            proof.put(field, target.get(field));
        }
        proof.put("settlementId", target.get("id"));
        proof.put("fragmentId", frozen.get("fragmentId"));
        proof.put("sourceResultDigest", original.get("resultDigest"));
        JSONObject sourcePayload = JSON.parseObject(target.getString("payload"));
        sourcePayload.remove(InventoryCostConsumptionEvidenceService.PROOF_FIELD);
        proof.put("sourcePayloadDigest", digestService.digest(sourcePayload));
        proof.put("recordedAmount", target.getBigDecimal("amount"));
        proof.put("consumedAmount", consumptions.stream().map(row -> row.getBigDecimal("amount"))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        proof.put("consumptions", consumptions.stream().map(row -> {
            JSONObject value = new JSONObject();
            for (String field : List.of("layerId", "quantity", "amount")) {
                value.put(field, row.get(field));
            }
            return value;
        }).toList());
        proof.put("proofDigest", digestService.digest(proof));
        JSONObject payload = JSON.parseObject(target.getString("payload"));
        if (Objects.equals(digestService.digest(payload.get(InventoryCostConsumptionEvidenceService.PROOF_FIELD)),
                digestService.digest(proof))) {
            plan.getResult().setStatus(2);
            plan.getResult().setReasonCode("ALREADY_CORRECT");
            plan.getResult().setAfterPayload(plan.getResult().getBeforePayload());
            return;
        }
        payload.put(InventoryCostConsumptionEvidenceService.PROOF_FIELD, proof);
        JSONObject update = new JSONObject();
        for (String field : List.of("id", "costResultVersion")) {
            update.put(field, target.get(field));
        }
        update.put("oldVersion", target.get("version"));
        update.put("oldPayload", target.getString("payload"));
        update.put("newPayload", payload.toJSONString());
        update.put("operatorId", operatorId);
        plan.getEvidenceUpdates().add(update);
        plan.getResult().setStatus(6);
        plan.getResult().setReasonCode("HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT");
        plan.getResult().setAfterPayload(payload.toJSONString());
        plan.issue("HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT", target.get("id"), "historicalLayerConsumption",
                null, proof, "按原封存结果及唯一真实层保存消费差量；历史记账金额、原切片和库存均不变");
        log.debug("已计划历史消费差量证明 settlementId={} layers={}", target.get("id"), consumptions.size());
    }

    /**
     * 算法订正只改变系统估值，原封存金额和原载荷必须仍能逐项验真。
     */
    private boolean correctedAmountMatches(JSONObject original, JSONObject target) {
        JSONObject payload = JSON.parseObject(target.getString("payload"));
        JSONObject correction = payload == null ? null : payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        if (correction == null) {
            return sameNumber(original.get("inventoryCostAmount"), target.get("amount"));
        }
        JSONObject unsigned = new JSONObject(correction);
        unsigned.remove("correctionDigest");
        return Objects.equals(correction.getInteger("schemaVersion"), 1)
                && Objects.equals(correction.getLong("settlementId"), target.getLong("id"))
                && Objects.equals(correction.getString("correctionDigest"), digestService.digest(unsigned))
                && Objects.equals(correction.getString("sourceResultDigest"), original.getString("resultDigest"))
                && correction.getString("inputDigest") != null && correction.getString("inputDigest").matches("[0-9a-f]{64}")
                && sameNumber(correction.get("originalAmount"), original.get("inventoryCostAmount"))
                && sameNumber(correction.get("algorithmAmount"), target.get("amount"));
    }

    private boolean sameNumber(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }

    /**
     * 对齐迁移落库LEFT(...,128)投影；完整原操作键仍由原结果摘要、事实键和流水身份共同绑定。
     */
    private String persistedOrderKey(JSONObject original) {
        String key = original.getString("settlementOrderKey");
        if (key == null) {
            key = "MIG:" + original.getString("costFactKey");
        }
        int count = key.codePointCount(0, key.length());
        return count <= 128 ? key : key.substring(0, key.offsetByCodePoints(0, 128));
    }
}
