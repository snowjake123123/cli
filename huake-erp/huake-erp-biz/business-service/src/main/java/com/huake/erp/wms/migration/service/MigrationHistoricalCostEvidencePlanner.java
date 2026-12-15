package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.service.inv.InventoryCostConsumptionEvidenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * 历史出库层证据补齐；沿原入库结转追到真实迁移层，禁止结转ID冒充层ID。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationHistoricalCostEvidencePlanner {
    private final MigrationDigestService digestService;
    private final MigrationHistoricalConsumptionProofPlanner consumptionProofPlanner;

    /**
     * 只修结果载荷的层来源，不修改任何原有效量额及修订版本。
     *
     * @param snapshot   原结转及同SKU完整入库结转、迁移层
     * @param operatorId 操作人
     * @return 原子证据计划
     */
    public MigrationCostRepairPlan plan(JSONObject snapshot, Long operatorId) {
        log.debug("核验历史成本完整来源 settlementId={}", snapshot.getJSONObject("target").get("id"));
        MigrationCostRepairPlan plan = new MigrationCostRepairPlan();
        InventoryRepairItemRespDto result = plan.getResult();
        JSONObject target = snapshot.getJSONObject("target");
        result.setTargetId(target.getLong("id"));
        result.setStep(1);
        result.setStatus(3);
        result.setUpdatedRows(0);
        result.setBeforePayload(digestService.canonicalize(snapshot));
        result.setEvidenceDigest(evidenceDigest(snapshot));
        boolean sourcesResolved = false;
        try {
            // 1. 原始切片作为唯一历史消耗依据，不能用当前层余额重新猜测历史FIFO。
            JSONObject payload = JSON.parseObject(target.getString("payload"));
            if (payload == null || !Boolean.TRUE.equals(payload.getBoolean("migration"))
                    || target.getInteger("status") != 2 || Boolean.TRUE.equals(payload.getBoolean("scopeTransferred"))) {
                throw new IllegalArgumentException("HISTORICAL_COST_PROGRAM_CONSTRAINT");
            }
            JSONObject correction = payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
            boolean scopeCorrected = correction != null && Objects.equals(correction.getInteger("schemaVersion"), 2);
            if (scopeCorrected && consumptionProofPlanner.frozenResult(snapshot) == null) {
                throw new IllegalArgumentException("HISTORICAL_COST_PROGRAM_CONSTRAINT");
            }
            JSONArray slices = scopeCorrected ? correction.getJSONArray("consumptions") : payload.getJSONArray("fifoLayers");
            if (slices == null || slices.isEmpty()) {
                throw new IllegalArgumentException("HISTORICAL_FIFO_SOURCE_SLICES_MISSING");
            }
            diagnoseSliceTotals(snapshot, slices, plan);
            if (supersededGeneration(snapshot)) {
                result.setStatus(2);
                result.setReasonCode("HISTORICAL_SUPERSEDED_GENERATION_EXCLUDED");
                result.setAfterPayload(result.getBeforePayload());
                plan.attachIssues();
                return plan;
            }
            List<JSONObject> changes = resolveChanges(snapshot, slices, plan);
            sourcesResolved = true;
            // 历史迁移只保存消费差量：独立协议保留原封存结果，不伪造历史前后值或版本。
            if ((payload.getJSONArray("layerChanges") == null || payload.getJSONArray("layerChanges").isEmpty())
                    && slices.toJavaList(JSONObject.class).stream().noneMatch(row -> row.containsKey("oldQuantity"))
                    && consumptionProofPlanner.frozenResult(snapshot) != null && plan.getLayerSourceUpdates().isEmpty()) {
                consumptionProofPlanner.plan(snapshot, changes, operatorId, plan);
                plan.attachIssues();
                return plan;
            }
            BigDecimal quantity = changes.stream().map(row -> row.getBigDecimal("quantity"))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal amount = changes.stream().map(row -> row.getBigDecimal("amount"))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (quantity.compareTo(target.getBigDecimal("quantity")) != 0
                    || amount.compareTo(target.getBigDecimal("amount")) != 0) {
                throw new IllegalArgumentException("HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH");
            }
            // 2. 已有正确消费证据零写；错误非空证据仅在完整历史切片能够证明时修正。
            if (plan.getLayerSourceUpdates().isEmpty() && validExisting(payload.getJSONArray("layerChanges"), changes)) {
                result.setStatus(2);
                result.setReasonCode("ALREADY_CORRECT");
                result.setAfterPayload(result.getBeforePayload());
                return plan;
            }
            validateHistoricalValues(slices, plan);
            if (!plan.getIssues().isEmpty()) {
                throw new IllegalArgumentException(plan.getIssues().get(0).getString("code"));
            }
            if (!plan.getLayerSourceUpdates().isEmpty()) {
                throw new IllegalArgumentException("HISTORICAL_LAYER_REFERENCES_REQUIRE_REPAIR");
            }
            List<JSONObject> proven = changes.stream().map(row -> {
                JSONObject value = new JSONObject(row);
                value.remove("quantity");
                value.remove("amount");
                return value;
            }).toList();
            payload.put("layerChanges", proven);
            JSONObject update = new JSONObject();
            update.put("id", target.getLong("id"));
            update.put("oldVersion", target.getLong("version"));
            update.put("costResultVersion", target.getLong("costResultVersion"));
            update.put("oldPayload", target.getString("payload"));
            update.put("newPayload", payload.toJSONString());
            update.put("operatorId", operatorId);
            plan.getEvidenceUpdates().add(update);
            result.setStatus(6);
            result.setReasonCode("HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT");
            plan.issue("HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT", target.get("id"), "layerChanges",
                    JSON.parseObject(target.getString("payload")).get("layerChanges"), proven,
                    "按唯一历史入库与原切片补齐真实层引用及已保存前后值，保持有效量额与版本");
            result.setAfterPayload(payload.toJSONString());
        } catch (IllegalArgumentException exception) {
            // 数据格式或程序异常属于执行未知，不能伪装成已确定的业务证据阻塞。
            if (exception.getMessage() == null || !exception.getMessage().matches("HISTORICAL_[A-Z0-9_]+")) {
                throw exception;
            }
            if (plan.getIssues().isEmpty()) {
                plan.issue(exception.getMessage(), target.getLong("id"), "historicalEvidence", target, null,
                        "核对原结转、冻结事实及迁移层；证据不足时不推测历史消费");
            }
            JSONObject original = JSON.parseObject(target.getString("payload"));
            validateHistoricalValues(original == null ? null : original.getJSONArray("fifoLayers"), plan);
            if (sourcesResolved && !plan.getLayerSourceUpdates().isEmpty()) {
                // 来源引用是独立可证动作；消费历史及金额仍留作未通过项，执行审计不得标整单修好。
                plan.getLayerSourceUpdates().forEach(row -> row.put("operatorId", operatorId));
                result.setStatus(6);
                result.setReasonCode("HISTORICAL_LAYER_SOURCE_REPAIRABLE_EVIDENCE_PENDING");
                plan.issue("HISTORICAL_COST_FOLLOWUP_REQUIRED", target.get("id"), "layerChanges", null, null,
                        "本计划仅补创建流水引用；历史消费前后值和金额未通过，执行后仍保留阻塞");
            } else {
                plan.getLayerSourceUpdates().clear();
                result.setReasonCode(exception.getMessage());
            }
            result.setAfterPayload(result.getBeforePayload());
        }
        plan.attachIssues();
        log.debug("历史成本来源核验完成 settlementId={} status={} sourceUpdates={} issues={}",
                result.getTargetId(), result.getStatus(), plan.getLayerSourceUpdates().size(), plan.getIssues().size());
        return plan;
    }

    /**
     * 支持账的附加消费证明不参与当前目标来源推导，避免前页补证使后页误报预检变化。
     * 原始快照仍完整保存并在临提交前重读、验后逐字段比较；当前目标证明及所有原量额均保留。
     */
    private String evidenceDigest(JSONObject snapshot) {
        JSONObject evidence = JSON.parseObject(snapshot.toJSONString());
        for (String field : List.of("settlements", "successors")) {
            JSONArray rows = evidence.getJSONArray(field);
            if (rows == null) {
                continue;
            }
            for (JSONObject row : rows.toJavaList(JSONObject.class)) {
                if (JSON.isValidObject(row.getString("payload"))) {
                    JSONObject payload = JSON.parseObject(row.getString("payload"));
                    payload.remove(InventoryCostConsumptionEvidenceService.PROOF_FIELD);
                    row.put("payload", payload);
                }
            }
        }
        return digestService.digest(evidence);
    }

    private List<JSONObject> resolveChanges(JSONObject snapshot, JSONArray slices, MigrationCostRepairPlan plan) {
        JSONObject target = snapshot.getJSONObject("target");
        List<JSONObject> settlements = snapshot.getJSONArray("settlements").toJavaList(JSONObject.class);
        List<JSONObject> layers = snapshot.getJSONArray("layers").toJavaList(JSONObject.class);
        List<JSONObject> changes = new ArrayList<>();
        int sourceIssuesBefore = plan.getIssues().size();
        List<JSONObject> frozenFacts = snapshot.getJSONArray("facts").toJavaList(JSONObject.class);
        // 单次规划保留每个键的全部原行；多切片共享查找索引，不改原快照或摘要。
        Map<Long, List<JSONObject>> settlementsById = indexedRows(settlements, row -> row.getLong("id"));
        Function<String, List<JSONObject>> factsByKey = factLookup(frozenFacts);
        Function<JSONObject, List<JSONObject>> relatedLayers = layerLookup(layers);
        for (JSONObject slice : slices.toJavaList(JSONObject.class)) {
            int before = plan.getIssues().size();
            try {
                List<JSONObject> sources = settlementsById.getOrDefault(slice.getLong("layerSettlementId"), List.of());
                validateOrigin(snapshot, sources, plan);
                changes.add(resolveSlice(target, sources, relatedLayers, factsByKey, slice, plan));
            } catch (IllegalArgumentException exception) {
                // 数据格式或程序异常属于执行未知，不能伪装成已确定的业务证据阻塞。
                if (exception.getMessage() == null || !exception.getMessage().matches("HISTORICAL_[A-Z0-9_]+")) {
                    throw exception;
                }
                if (plan.getIssues().size() == before) {
                    plan.issue(exception.getMessage(), slice.getLong("layerSettlementId"), "fifoLayers", target, slice,
                            "按该入库结转查实原始切片、冻结事实及迁移层；其他切片继续独立核验");
                }
            }
        }
        if (plan.getIssues().size() > sourceIssuesBefore) {
            validateHistoricalValues(slices, plan);
            plan.issue("DEPENDENT_CHECK_NOT_RUN", target.getLong("id"), "quantity/amount", target, null,
                    "来源切片不完整，未以部分切片判定全量消费守恒");
            throw new IllegalArgumentException(plan.getIssues().get(0).getString("code"));
        }
        if (changes.stream().map(row -> row.getLong("layerId")).distinct().count() != changes.size()) {
            throw new IllegalArgumentException("HISTORICAL_FIFO_DUPLICATE_SOURCE_SLICE");
        }
        return changes;
    }

    private JSONObject resolveSlice(JSONObject target, List<JSONObject> sources,
                                    Function<JSONObject, List<JSONObject>> relatedLayers,
                                    Function<String, List<JSONObject>> factsByKey, JSONObject slice, MigrationCostRepairPlan plan) {
        int before = plan.getIssues().size();
        BigDecimal quantity = slice.getBigDecimal("quantity");
        BigDecimal amount = slice.getBigDecimal("amount");
        if (quantity == null || quantity.signum() <= 0) {
            plan.issue("HISTORICAL_FIFO_SLICE_INVALID", slice.get("layerSettlementId"), "quantity", quantity, null,
                    "核实原切片正数量，禁止从当前层余额反推");
        }
        if (amount == null || amount.signum() < 0) {
            plan.issue("HISTORICAL_FIFO_SLICE_INVALID", slice.get("layerSettlementId"), "amount", amount, null,
                    "核实原切片非负金额，不重新定价");
        }
        if (sources.size() != 1) {
            plan.issue("HISTORICAL_INBOUND_SETTLEMENT_MISSING_OR_CONFLICT", slice.get("layerSettlementId"),
                    "layerSettlementId", slice.get("layerSettlementId"), sources.stream().map(row -> row.get("id")).toList(),
                    "补齐唯一原始入库结转；尚未校验依赖该入库的冻结事实与层身份");
            throw new IllegalArgumentException(plan.getIssues().get(before).getString("code"));
        }
        JSONObject inbound = sources.get(0);
        if (inbound.getLong("movementDetailId") == null || inbound.getLong("movementDetailId") <= 0
                || inbound.getString("factKey") == null || inbound.getString("factKey").isBlank()) {
            plan.issue("HISTORICAL_INBOUND_SETTLEMENT_MISSING_OR_CONFLICT", inbound.get("id"), "factKey/movementDetailId",
                    inbound.get("factKey"), inbound.get("movementDetailId"), "原入库必须具有真实冻结事实键与正流水明细ID");
        }
        reportDimensions(plan, "HISTORICAL_INBOUND_SETTLEMENT_MISSING_OR_CONFLICT", target, inbound,
                List.of("pdId", "skuPdId", "warehouseType", "costScopeType", "orderType", "orderId", "orderLineId"));
        JSONObject expected = new JSONObject();
        expected.put("settlementType", 0);
        expected.put("costMethod", 1);
        expected.put("status", 2);
        reportDimensions(plan, "HISTORICAL_INBOUND_SETTLEMENT_MISSING_OR_CONFLICT", expected, inbound,
                List.of("settlementType", "costMethod", "status"));
        List<JSONObject> facts = factsByKey.apply(inbound.getString("factKey")).stream()
                .filter(row -> sameScalar(row.get("replayBatchId"), inbound.get("replayBatchId"))).toList();
        if (facts.size() != 1) {
            plan.issue("HISTORICAL_FROZEN_INBOUND_FACT_MISSING_OR_CONFLICT", inbound.get("id"), "factKey",
                    inbound.get("factKey"), null, "补齐原入库冻结事实，不以当前余额替代");
        }
        JSONObject factExpected = new JSONObject(inbound);
        factExpected.put("inventoryMovementId", inbound.get("movementId"));
        factExpected.put("inventoryMovementDetailId", inbound.get("movementDetailId"));
        factExpected.put("changeDirection", "INCREASE");
        for (JSONObject fact : facts) {
            reportDimensions(plan, "HISTORICAL_FROZEN_INBOUND_FACT_MISSING_OR_CONFLICT", factExpected, fact,
                    List.of("inventoryMovementId", "inventoryMovementDetailId", "pdId", "skuPdId", "changeDirection", "quantity"));
        }
        List<JSONObject> candidates = resolveLayerSources(inbound, relatedLayers.apply(inbound), slice, plan);
        if (plan.getIssues().size() > before) {
            throw new IllegalArgumentException(plan.getIssues().get(before).getString("code"));
        }
        JSONObject change = new JSONObject();
        change.put("layerId", candidates.get(0).getLong("id"));
        change.put("quantity", quantity);
        change.put("amount", amount);
        // 只接受历史载荷实际保存的前后值；不能把消费差量伪装成历史余额或虚构版本。
        for (String field : List.of("oldQuantity", "newQuantity", "oldAmount", "newAmount",
                "oldStatus", "newStatus", "oldVersion")) {
            if (slice.containsKey(field)) {
                change.put(field, slice.get(field));
            }
        }
        return change;
    }

    /**
     * 原IBD身份是历史成本范围的前置证据，当前归属及冻结订单不参与推定。
     */
    private void validateOrigin(JSONObject snapshot, List<JSONObject> inbounds, MigrationCostRepairPlan plan) {
        if (inbounds.size() != 1) {
            return;
        }
        JSONObject inbound = inbounds.get(0);
        List<JSONObject> origins = snapshot.getJSONArray("origins") == null ? List.of()
                : snapshot.getJSONArray("origins").toJavaList(JSONObject.class).stream()
                .filter(row -> inbound.getLong("movementDetailId") != null && Objects.equals(row.getLong("receiptMovementDetailId"),
                        inbound.getLong("movementDetailId"))).toList();
        if (origins.size() != 1 || !Objects.equals(origins.get(0).getInteger("originStatus"), 0)) {
            plan.issue("HISTORICAL_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", inbound.get("id"), "receiptMovementDetailId",
                    inbound.get("movementDetailId"), origins, "按原实收核验旧IBD公共标记或唯一真实销售/售后订单，禁止按占用订单推定");
            return;
        }
        JSONObject expected = new JSONObject(origins.get(0));
        Integer scope = expected.getInteger("costScopeType");
        if (!Objects.equals(scope, 0) && (!Objects.equals(scope, 1) || expected.getInteger("orderType") == null
                || !List.of(12, 13, 40, 62).contains(expected.getInteger("orderType")) || expected.getLong("orderId") == null
                || expected.getLong("orderId") <= 0 || expected.getLong("orderLineId") == null || expected.getLong("orderLineId") <= 0)) {
            plan.issue("HISTORICAL_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", inbound.get("id"), "originOrder", inbound, expected,
                    "原IBD必须唯一解析公共或真实销售/售后订单行");
            return;
        }
        if (Objects.equals(scope, 0)) {
            expected.put("orderType", 0);
            expected.put("orderId", 0);
            expected.put("orderLineId", 0);
        }
        JSONObject target = snapshot.getJSONObject("target");
        boolean legacyPublic = historicalPublicScope(snapshot, target, inbound);
        for (JSONObject actual : List.of(target, inbound)) {
            reportDimensions(plan, "HISTORICAL_ORIGINAL_INBOUND_SCOPE_CONFLICT", expected, actual,
                    List.of("pdId", "skuPdId", "warehouseType"));
            if (!legacyPublic) {
                reportDimensions(plan, "HISTORICAL_ORIGINAL_INBOUND_SCOPE_CONFLICT", expected, actual,
                        List.of("costScopeType", "orderType", "orderId", "orderLineId"));
            }
        }
        if (!sameScalar(inbound.get("replayBatchId"), target.get("replayBatchId"))
                || !provenMovement(snapshot, inbound, 3) || !provenMovement(snapshot, target, 9)) {
            plan.issue("HISTORICAL_CURRENT_GENERATION_SOURCE_UNPROVEN", target.get("id"), "migrationGeneration",
                    target.get("replayBatchId"), inbound.get("replayBatchId"),
                    "核实同一有效代的冻结事实、真实入出库完整身份及唯一成功原IBD/OBD映射");
        }
    }

    private List<JSONObject> resolveLayerSources(JSONObject inbound, List<JSONObject> layers, JSONObject slice,
                                                 MigrationCostRepairPlan plan) {
        String layerNo = "MIG-LAYER-" + inbound.getString("factKey");
        List<JSONObject> related = layers.stream().filter(row -> Objects.equals(row.getString("sourceKey"), inbound.getString("factKey"))
                || Objects.equals(row.getString("layerNo"), layerNo)
                || Objects.equals(row.getLong("movementId"), inbound.getLong("movementId"))
                && Objects.equals(row.getLong("movementDetailId"), inbound.getLong("movementDetailId"))).toList();
        JSONObject expected = new JSONObject(inbound);
        expected.put("sourceKey", inbound.get("factKey"));
        expected.put("layerNo", layerNo);
        List<JSONObject> candidates = related.stream().filter(row -> sameDimension(row, inbound)
                && Objects.equals(row.getString("sourceKey"), inbound.getString("factKey"))
                && (sameScalar(row.get("movementId"), inbound.get("movementId"))
                && sameScalar(row.get("movementDetailId"), inbound.get("movementDetailId"))
                || Objects.equals(row.getLong("movementId"), 0L) && Objects.equals(row.getLong("movementDetailId"), 0L))
                && sameScalar(row.get("originalQuantity"), inbound.get("quantity"))
                && sameScalar(row.get("originalAmount"), inbound.get("amount"))
                && List.of(0, 1).contains(row.getInteger("status"))
                && Objects.equals(row.getString("layerNo"), layerNo)).toList();
        if (candidates.size() != 1) {
            plan.issue("HISTORICAL_MIGRATION_LAYER_SOURCE_MISSING_OR_CONFLICT", inbound.get("id"), "layerIds", 1,
                    candidates.stream().map(row -> row.get("id")).toList(), "核实唯一完整身份迁移层，不任选或合并候选");
            // 不相关层不干扰严格定位；仅在完整候选缺失时展示差异，不据此认可同源其他订单专项层。
            if (candidates.isEmpty()) {
                for (JSONObject layer : related) {
                    reportDimensions(plan, "HISTORICAL_MIGRATION_LAYER_SOURCE_MISSING_OR_CONFLICT", expected, layer,
                            List.of("pdId", "skuPdId", "warehouseType", "costScopeType", "orderType", "orderId", "orderLineId",
                                    "sourceKey", "layerNo", "movementId", "movementDetailId"));
                }
            }
        }
        if (candidates.size() == 1 && Objects.equals(candidates.get(0).getLong("movementDetailId"), 0L)) {
            JSONObject update = new JSONObject(candidates.get(0));
            update.put("oldVersion", update.get("version"));
            update.put("movementId", inbound.get("movementId"));
            update.put("movementDetailId", inbound.get("movementDetailId"));
            if (plan.getLayerSourceUpdates().stream().noneMatch(row -> sameScalar(row.get("id"), update.get("id")))) {
                plan.getLayerSourceUpdates().add(update);
            }
        }
        for (String field : List.of("quantity", "amount")) {
            BigDecimal original = inbound.getBigDecimal(field);
            BigDecimal consumed = slice.getBigDecimal(field);
            if (original == null || consumed != null && consumed.compareTo(original) > 0) {
                plan.issue("HISTORICAL_MIGRATION_LAYER_SOURCE_MISSING_OR_CONFLICT", inbound.get("id"), field,
                        original, consumed, "原入库量额必须能支持该历史切片，不修改原有效金额数量");
            }
        }
        return candidates;
    }

    private void reportDimensions(MigrationCostRepairPlan plan, String code, JSONObject expected,
                                  JSONObject source, List<String> fields) {
        for (String field : fields) {
            Object left = expected.get(field);
            Object right = source.get(field);
            boolean matches = sameScalar(left, right);
            if (!matches) {
                plan.issue(code, source.containsKey("id") ? source.get("id") : source.get("costFactKey"), field, left, right,
                        "核实该来源的实际字段，不能按当前余额或其他维度替代历史来源");
            }
        }
    }

    private boolean validExisting(JSONArray existing, List<JSONObject> expected) {
        if (existing == null || existing.size() != expected.size()) {
            return false;
        }
        List<JSONObject> actual = existing.toJavaList(JSONObject.class);
        for (JSONObject wanted : expected) {
            List<JSONObject> matches = actual.stream().filter(row -> Objects.equals(row.getLong("layerId"),
                    wanted.getLong("layerId"))).toList();
            if (matches.size() != 1) {
                return false;
            }
            JSONObject row = matches.get(0);
            if (List.of("oldQuantity", "newQuantity", "oldAmount", "newAmount", "oldStatus", "newStatus", "oldVersion")
                    .stream().anyMatch(field -> wanted.containsKey(field) && !sameScalar(wanted.get(field), row.get(field)))) {
                return false;
            }
            if (!validHistoricalState(row) || row.getBigDecimal("oldQuantity") == null || row.getBigDecimal("newQuantity") == null
                    || row.getBigDecimal("oldAmount") == null || row.getBigDecimal("newAmount") == null
                    || row.getBigDecimal("oldQuantity").subtract(row.getBigDecimal("newQuantity"))
                    .compareTo(wanted.getBigDecimal("quantity")) != 0
                    || row.getBigDecimal("oldAmount").subtract(row.getBigDecimal("newAmount"))
                    .compareTo(wanted.getBigDecimal("amount")) != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * 已有消费证据必须具有真实非负整数版本和与剩余数量一致的前后状态。
     */
    private boolean validHistoricalState(JSONObject row) {
        BigDecimal version = row.getBigDecimal("oldVersion");
        if (version == null || version.signum() < 0 || version.stripTrailingZeros().scale() > 0) {
            return false;
        }
        for (String prefix : List.of("old", "new")) {
            BigDecimal quantity = row.getBigDecimal(prefix + "Quantity");
            BigDecimal amount = row.getBigDecimal(prefix + "Amount");
            if (quantity == null || amount == null || quantity.signum() < 0 || amount.signum() < 0
                    || !sameScalar(row.get(prefix + "Status"), quantity.signum() == 0 ? 1 : 0)) {
                return false;
            }
        }
        return true;
    }

    private void validateHistoricalValues(JSONArray slices, MigrationCostRepairPlan plan) {
        String code = "HISTORICAL_LAYER_BEFORE_AFTER_EVIDENCE_MISSING";
        if (slices == null) {
            return;
        }
        for (JSONObject slice : slices.toJavaList(JSONObject.class)) {
            if (!validHistoricalState(slice)) {
                plan.issue(code, slice.get("layerSettlementId"), "status/version", null, null,
                        "历史状态必须对应真实剩余量，版本必须为实际非负整数，不能以默认值替代");
            }
            for (String field : List.of("oldQuantity", "newQuantity", "oldAmount", "newAmount", "oldStatus", "newStatus", "oldVersion")) {
                if (slice.get(field) == null) {
                    plan.issue(code, slice.get("layerSettlementId"), field, null, null,
                            "恢复该切片实际保存的历史前后值，禁止按消费差量虚构余额或版本");
                }
            }
            for (String field : List.of("oldQuantity", "newQuantity", "oldAmount", "newAmount", "oldVersion")) {
                if (slice.getBigDecimal(field) != null && slice.getBigDecimal(field).signum() < 0) {
                    plan.issue(code, slice.get("layerSettlementId"), field, slice.get(field), null, "历史量额与版本不能为负");
                }
            }
            for (String field : List.of("oldStatus", "newStatus")) {
                if (slice.getInteger(field) != null && !List.of(0, 1).contains(slice.getInteger(field))) {
                    plan.issue(code, slice.get("layerSettlementId"), field, slice.get(field), List.of(0, 1), "核实原层历史状态");
                }
            }
            for (String field : List.of("Quantity", "Amount")) {
                BigDecimal old = slice.getBigDecimal("old" + field);
                BigDecimal updated = slice.getBigDecimal("new" + field);
                BigDecimal consumed = slice.getBigDecimal(field.toLowerCase());
                if (old != null && updated != null && consumed != null && old.subtract(updated).compareTo(consumed) != 0) {
                    plan.issue(code, slice.get("layerSettlementId"), field.toLowerCase() + "Delta", consumed, old.subtract(updated),
                            "历史前后差量必须与切片实际消费一致，禁止重写有效量额");
                }
            }
        }
    }

    /**
     * 量额合计是原载荷可独立核对的事实，不因来源失败隐藏已知金额差。
     */
    private void diagnoseSliceTotals(JSONObject snapshot, JSONArray slices, MigrationCostRepairPlan plan) {
        JSONObject target = snapshot.getJSONObject("target");
        for (String field : List.of("quantity", "amount")) {
            List<JSONObject> rows = slices.toJavaList(JSONObject.class);
            if (target.getBigDecimal(field) == null || rows.stream().anyMatch(row -> row.getBigDecimal(field) == null)) {
                plan.issue("DEPENDENT_CHECK_NOT_RUN", target.get("id"), "fifoLayers." + field, null, null,
                        "切片量额缺值，不能用0代替后计算合计");
                continue;
            }
            BigDecimal total = rows.stream().map(row -> row.getBigDecimal(field)).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(target.getBigDecimal(field)) != 0) {
                // 只有与原封存结果完全相同的金额差才允许消费协议分别保留两种口径。
                if (field.equals("amount") && consumptionProofPlanner.frozenResult(snapshot) != null) {
                    continue;
                }
                plan.issue("HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH", target.get("id"), field,
                        target.get(field), total, "保留原结转和切片金额，独立证明差额及未来逆向预算，不能因补来源放行");
            }
        }
    }

    /**
     * 当前迁移代的原冻结事实、真实流水、原业务映射及ERP/WMS批次桥接必须同时唯一成立。
     */
    private boolean provenMovement(JSONObject snapshot, JSONObject settlement, int action) {
        List<JSONObject> live = jsonRows(snapshot, "liveMovements").stream().filter(row ->
                sameScalar(row.get("requestedMovementDetailId"), settlement.get("movementDetailId"))).toList();
        List<JSONObject> facts = jsonRows(snapshot, "facts").stream().filter(row ->
                sameScalar(row.get("replayBatchId"), settlement.get("replayBatchId"))
                        && Objects.equals(row.getString("costFactKey"), settlement.getString("factKey"))).toList();
        if (live.size() != 1 || facts.size() != 1 || !positive(settlement, "sourceMigrationBatchId")) {
            return false;
        }
        JSONObject row = live.get(0);
        JSONObject fact = facts.get(0);
        JSONObject payload = JSON.parseObject(settlement.getString("payload"));
        String table = action == 3 ? "wms_inv_ibd_record" : "wms_inv_obd_record";
        if (payload == null || !Boolean.TRUE.equals(payload.getBoolean("migration")) || !positive(row, "mapId")
                || !Objects.equals(row.getInteger("actionType"), action)
                || !table.equals(row.getString("migrationSourceTable"))
                || !sameScalar(row.get("migrationBatchId"), settlement.get("sourceMigrationBatchId"))
                || !Objects.equals(settlement.getString("factKey"), "MIG-COST-" + settlement.getLong("movementDetailId"))
                || !sameMigrationSourceKey(row, fact, settlement)
                || !sameScalar(fact.get("inventoryMovementId"), settlement.get("movementId"))
                || !sameScalar(fact.get("inventoryMovementDetailId"), settlement.get("movementDetailId"))
                || !Objects.equals(fact.getInteger("actionType"), action)
                || !table.equals(fact.getString("migrationSourceTable"))) {
            return false;
        }
        for (String field : List.of("movementId", "movementDetailId", "pdId", "skuPdId", "warehouseType", "quantity")) {
            if (!sameScalar(row.get(field), settlement.get(field))) {
                return false;
            }
        }
        return List.of("pdId", "skuPdId", "warehouseType", "quantity").stream()
                .allMatch(field -> sameScalar(fact.get(field), settlement.get(field)));
    }

    /**
     * 实收映射保留原IBD主键，分片流水事实使用主键加分片键；结转键按迁移SQL的LEFT(...,128)落库。
     * 先精确绑定完整来源和分片，再比较落库投影；完整事实键及流水身份仍由调用方独立核实。
     */
    private boolean sameMigrationSourceKey(JSONObject movement, JSONObject fact, JSONObject settlement) {
        String primary = movement.getString("migrationSourcePrimaryKey");
        String subKey = Objects.toString(movement.getString("migrationSourceSubKey"), "");
        if (primary == null || primary.isBlank()
                || !subKey.equals(Objects.toString(fact.getString("migrationSourceSubKey"), ""))) {
            return false;
        }
        String source = primary + (subKey.isEmpty() ? "" : ":" + subKey);
        if (!source.equals(fact.getString("migrationSourcePrimaryKey"))) {
            return false;
        }
        String key = fact.getString("migrationSourceTable") + ":" + source + ":" + settlement.getString("factKey");
        String persisted = key.codePointCount(0, key.length()) <= 128
                ? key : key.substring(0, key.offsetByCodePoints(0, 128));
        return persisted.equals(settlement.getString("settlementOrderKey"));
    }

    private boolean historicalPublicScope(JSONObject snapshot, JSONObject target, JSONObject inbound) {
        return sameScalar(target.get("replayBatchId"), inbound.get("replayBatchId"))
                && publicCostPair(snapshot, target, 9) && publicCostPair(snapshot, inbound, 3);
    }

    /**
     * 公共历史口径必须由同代完整FIFO/MWAM双账、冻结事实及真实流水共同证明。
     */
    private boolean publicCostPair(JSONObject snapshot, JSONObject settlement, int action) {
        List<JSONObject> pair = jsonRows(snapshot, "settlements").stream().filter(row ->
                sameScalar(row.get("replayBatchId"), settlement.get("replayBatchId"))
                        && sameScalar(row.get("movementDetailId"), settlement.get("movementDetailId"))).toList();
        if (pair.size() != 2 || pair.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2
                || !provenMovement(snapshot, settlement, action)) {
            return false;
        }
        return pair.stream().allMatch(row -> List.of(0, 1).contains(row.getInteger("costMethod"))
                && sameScalar(row.get("status"), 2)
                && List.of("costScopeType", "orderType", "orderId", "orderLineId").stream()
                .allMatch(field -> sameScalar(row.get(field), 0))
                && List.of("pdId", "skuPdId", "warehouseType", "movementId", "quantity", "settlementType",
                        "factKey", "settlementOrderKey", "costResultVersion", "sourceMigrationBatchId").stream()
                .allMatch(field -> settlement.get(field) != null && sameScalar(row.get(field), settlement.get(field)))
                && provenMovement(snapshot, row, action));
    }

    /**
     * 同一原OBD已由现行代完整替代且旧实物链、层及逆向引用均不存在，才仅从当前修复范围跳过旧账。
     */
    private boolean supersededGeneration(JSONObject snapshot) {
        JSONObject target = snapshot.getJSONObject("target");
        if (!Objects.equals(target.getInteger("settlementType"), 1) || positive(target, "sourceMigrationBatchId")
                || !unreferenced(snapshot, target.getLong("id"))
                || !missingMovement(snapshot, target.getLong("movementDetailId"))) {
            return false;
        }
        List<JSONObject> successors = jsonRows(snapshot, "successors");
        if (successors.size() != 1 || !provenMovement(snapshot, successors.get(0), 9)) {
            return false;
        }
        JSONObject replacement = successors.get(0);
        String originalSource = frozenBusinessSource(snapshot, target);
        if (originalSource == null || !originalSource.equals(frozenBusinessSource(snapshot, replacement))
                || !List.of("pdId", "skuPdId", "warehouseType", "quantity", "amount").stream()
                .allMatch(field -> sameScalar(target.get(field), replacement.get(field)))) {
            return false;
        }
        List<JSONObject> pair = jsonRows(snapshot, "settlements").stream().filter(row ->
                sameScalar(row.get("movementDetailId"), replacement.get("movementDetailId"))
                        && sameScalar(row.get("replayBatchId"), replacement.get("replayBatchId"))).toList();
        if (pair.size() != 2 || pair.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2
                || pair.stream().anyMatch(row -> !Objects.equals(row.getInteger("status"), 2)
                || !Objects.equals(row.getInteger("settlementType"), 1)
                || !List.of(0, 1).contains(row.getInteger("costMethod"))
                || !sameScalar(row.get("quantity"), replacement.get("quantity")) || !provenMovement(snapshot, row, 9)
                || !List.of("pdId", "skuPdId", "warehouseType", "movementId", "factKey", "settlementOrderKey",
                        "costScopeType", "orderType", "orderId", "orderLineId", "costResultVersion").stream()
                .allMatch(field -> sameScalar(row.get(field), replacement.get(field))))) {
            return false;
        }
        JSONArray slices = JSON.parseObject(target.getString("payload")).getJSONArray("fifoLayers");
        for (JSONObject slice : slices.toJavaList(JSONObject.class)) {
            List<JSONObject> sources = jsonRows(snapshot, "settlements").stream()
                    .filter(row -> sameScalar(row.get("id"), slice.get("layerSettlementId"))).toList();
            if (sources.size() != 1 || !sameScalar(sources.get(0).get("replayBatchId"), target.get("replayBatchId"))
                    || !unreferenced(snapshot, sources.get(0).getLong("id"), target.getLong("id"))
                    || !missingMovement(snapshot, sources.get(0).getLong("movementDetailId"))
                    || jsonRows(snapshot, "layers").stream().anyMatch(layer ->
                    Objects.equals(layer.getString("sourceKey"), sources.get(0).getString("factKey")))) {
                return false;
            }
        }
        JSONObject replacementSnapshot = new JSONObject(snapshot);
        replacementSnapshot.put("target", replacement);
        JSONObject replacementPayload = JSON.parseObject(replacement.getString("payload"));
        JSONArray currentSlices = replacementPayload == null ? null : replacementPayload.getJSONArray("fifoLayers");
        if (currentSlices == null || currentSlices.isEmpty()) {
            return false;
        }
        MigrationCostRepairPlan proof = new MigrationCostRepairPlan();
        Map<Long, List<JSONObject>> settlementsById = null;
        Function<String, List<JSONObject>> factsByKey = null;
        Function<JSONObject, List<JSONObject>> relatedLayers = null;
        for (JSONObject slice : currentSlices.toJavaList(JSONObject.class)) {
            if (jsonRows(snapshot, "settlements").stream()
                    .filter(row -> sameScalar(row.get("id"), slice.get("layerSettlementId"))).count() != 1) {
                return false;
            }
            try {
                // 旧代替代资格先按原标量规则核验，未通过时不提前读取依赖证据。
                if (settlementsById == null) {
                    settlementsById = indexedRows(jsonRows(snapshot, "settlements"), row -> row.getLong("id"));
                    factsByKey = factLookup(jsonRows(snapshot, "facts"));
                    relatedLayers = layerLookup(jsonRows(snapshot, "layers"));
                }
                List<JSONObject> sources = settlementsById.getOrDefault(slice.getLong("layerSettlementId"), List.of());
                validateOrigin(replacementSnapshot, sources, proof);
                resolveSlice(replacement, sources, relatedLayers, factsByKey, slice, proof);
            } catch (IllegalArgumentException exception) {
                if (exception.getMessage() == null || !exception.getMessage().matches("HISTORICAL_[A-Z0-9_]+")) {
                    throw exception;
                }
                return false;
            }
        }
        return proof.getIssues().isEmpty();
    }

    private boolean unreferenced(JSONObject snapshot, Long id) {
        return unreferenced(snapshot, id, null);
    }

    /**
     * 原入库仅允许本次待排除旧出库自身的原消费引用；其他有效消费或逆向引用均阻塞。
     */
    private boolean unreferenced(JSONObject snapshot, Long id, Long ownConsumerId) {
        List<JSONObject> rows = jsonRows(snapshot, "references").stream()
                .filter(row -> Objects.equals(row.getLong("targetId"), id)).toList();
        return !rows.isEmpty() && rows.stream().allMatch(row -> row.get("referenceId") == null
                || "FIFO_SLICE".equals(row.getString("referenceType"))
                && ownConsumerId != null && Objects.equals(row.getLong("referenceId"), ownConsumerId));
    }

    /**
     * 老账载荷可未保存源键，必须由同代冻结事实及完整结转键共同证明原业务身份。
     */
    private String frozenBusinessSource(JSONObject snapshot, JSONObject settlement) {
        List<JSONObject> facts = jsonRows(snapshot, "facts").stream().filter(row ->
                sameScalar(row.get("replayBatchId"), settlement.get("replayBatchId"))
                        && Objects.equals(row.getString("costFactKey"), settlement.getString("factKey"))).toList();
        if (facts.size() != 1) {
            return null;
        }
        JSONObject fact = facts.get(0);
        String source = fact.getString("migrationSourcePrimaryKey");
        if (!"wms_inv_obd_record".equals(fact.getString("migrationSourceTable")) || source == null
                || !source.matches("[0-9]+") || !Objects.equals(settlement.getString("settlementOrderKey"),
                "wms_inv_obd_record:" + source + ":" + settlement.getString("factKey"))
                || !sameScalar(fact.get("inventoryMovementDetailId"), settlement.get("movementDetailId"))
                || !sameScalar(fact.get("inventoryMovementId"), settlement.get("movementId"))
                || !sameScalar(fact.get("actionType"), 9)
                || !List.of("pdId", "skuPdId", "warehouseType", "quantity").stream()
                .allMatch(field -> sameScalar(fact.get(field), settlement.get(field)))) {
            return null;
        }
        return "wms_inv_obd_record:" + source;
    }

    private boolean missingMovement(JSONObject snapshot, Long id) {
        List<JSONObject> rows = jsonRows(snapshot, "liveMovements").stream()
                .filter(row -> Objects.equals(row.getLong("requestedMovementDetailId"), id)).toList();
        return id != null && id > 0 && rows.size() == 1
                && rows.get(0).get("movementDetailId") == null && rows.get(0).get("movementId") == null;
    }

    private List<JSONObject> jsonRows(JSONObject snapshot, String field) {
        return snapshot.getJSONArray(field) == null ? List.of() : snapshot.getJSONArray(field).toJavaList(JSONObject.class);
    }

    /**
     * 保留同键全部候选及NULL键，重复证据仍交给原唯一性校验。
     */
    private <T> Map<T, List<JSONObject>> indexedRows(List<JSONObject> rows, Function<JSONObject, T> key) {
        Map<T, List<JSONObject>> result = new LinkedHashMap<>();
        for (JSONObject row : rows) {
            result.computeIfAbsent(key.apply(row), ignored -> new ArrayList<>()).add(row);
        }
        return result;
    }

    /**
     * 空行不在建立索引时提前报错；仍由原依赖检查决定是否访问及拒绝该证据。
     */
    private Function<String, List<JSONObject>> factLookup(List<JSONObject> facts) {
        if (facts.stream().anyMatch(Objects::isNull)) {
            return key -> facts.stream().filter(row -> Objects.equals(row.getString("costFactKey"), key)).toList();
        }
        Map<String, List<JSONObject>> index = indexedRows(facts, row -> row.getString("costFactKey"));
        return key -> index.getOrDefault(key, List.of());
    }

    /**
     * 三种来源条件只合并原行位置；同一行多条件命中不放大，真实重复行不去重。
     */
    private Function<JSONObject, List<JSONObject>> layerLookup(List<JSONObject> layers) {
        if (layers.stream().anyMatch(Objects::isNull)) {
            return inbound -> layers;
        }
        Map<String, List<Integer>> sourceKeys = new LinkedHashMap<>();
        Map<String, List<Integer>> layerNos = new LinkedHashMap<>();
        Map<List<Long>, List<Integer>> movements = new LinkedHashMap<>();
        BitSet unindexed = new BitSet(layers.size());
        for (int position = 0; position < layers.size(); position++) {
            JSONObject layer = layers.get(position);
            sourceKeys.computeIfAbsent(layer.getString("sourceKey"), ignored -> new ArrayList<>()).add(position);
            layerNos.computeIfAbsent(layer.getString("layerNo"), ignored -> new ArrayList<>()).add(position);
            try {
                List<Long> key = Arrays.asList(layer.getLong("movementId"), layer.getLong("movementDetailId"));
                movements.computeIfAbsent(key, ignored -> new ArrayList<>()).add(position);
            } catch (RuntimeException invalidIdentity) {
                // 格式异常行仍进入原谓词，保留原OR短路及异常行为，不能被索引隐藏。
                log.warn("成本层流水身份无法索引，保留原位置参与原规则校验，position={}", position);
                unindexed.set(position);
            }
        }
        return inbound -> {
            List<Long> movement;
            try {
                movement = Arrays.asList(inbound.getLong("movementId"), inbound.getLong("movementDetailId"));
            } catch (RuntimeException invalidIdentity) {
                log.warn("原入库流水身份无法索引，回退原完整成本层校验");
                return layers;
            }
            BitSet positions = (BitSet) unindexed.clone();
            sourceKeys.getOrDefault(inbound.getString("factKey"), List.of()).forEach(positions::set);
            layerNos.getOrDefault("MIG-LAYER-" + inbound.getString("factKey"), List.of()).forEach(positions::set);
            movements.getOrDefault(movement, List.of()).forEach(positions::set);
            return positions.stream().mapToObj(layers::get).toList();
        };
    }

    private boolean positive(JSONObject row, String field) {
        return row.getLong(field) != null && row.getLong(field) > 0;
    }

    private boolean sameScalar(Object left, Object right) {
        if (left instanceof Number && right instanceof Number) {
            return new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
        }
        if (left instanceof Number && right instanceof String || left instanceof String && right instanceof Number) {
            String text = left instanceof String ? left.toString() : right.toString();
            return text.matches("[+-]?[0-9]+(?:\\.[0-9]+)?")
                    && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
        }
        return Objects.equals(left, right);
    }

    private boolean sameDimension(JSONObject left, JSONObject right) {
        return List.of("pdId", "skuPdId", "warehouseType", "costScopeType", "orderType", "orderId", "orderLineId")
                .stream().allMatch(name -> sameScalar(left.get(name), right.get(name)));
    }
}
