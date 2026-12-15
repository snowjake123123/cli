package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.service.inv.InventoryCostConsumptionEvidenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 原专项误落公共的完整历史组补修，保留冻结载荷并订正财务范围、估值和消费证据。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationHistoricalScopeCostPlanner {
    private final MigrationDigestService digestService;
    private final MigrationHistoricalValuationPlanner historicalPlanner;
    private final MigrationHistoricalConsumptionProofPlanner proofPlanner;
    private final MigrationScopedCostReplay replay;
    private final MigrationHistoricalTransferCostPlanner transferPlanner;
    private final MigrationPendingTransferCostProof pendingTransferProof;
    @Autowired
    private MigrationHistoricalInboundReversalProof reversalProof;

    /**
     * 按原IBD及原出库来源证明公共与专项，整组重算，不按当前公共标记猜测历史。
     *
     * @param group 完整SKU仓别组及双库证据
     * @param operatorId 原任务操作人
     * @return 全有或全无补修计划；缺证、转移和未知事件继续阻塞
     */
    public MigrationCostRepairPlan plan(JSONObject group, Long operatorId) {
        log.debug("开始专项完整组历史计价 target={}", group.get("targetId"));
        MigrationCostRepairPlan plan = new MigrationCostRepairPlan();
        var result = plan.getResult();
        result.setTargetId(group.getLong("targetId"));
        result.setStep(2);
        result.setStatus(3);
        result.setUpdatedRows(0);
        result.setBeforePayload(digestService.canonicalize(group));
        result.setAfterPayload(result.getBeforePayload());
        result.setEvidenceDigest(digestService.digest(group));
        try {
            // 原始证据参与预检摘要，只有完整未收调拨与冻结双证时才创建独立纠正视图。
            plan.getTransitIdentityUpdates().addAll(MigrationTransitIdentityRepairPlanner.updates(group));
            if (!plan.getTransitIdentityUpdates().isEmpty()) {
                group = MigrationTransitIdentityRepairPlanner.correctedView(group, plan.getTransitIdentityUpdates(), false);
            }
            // 1. 先核实完整原账与历史范围，不能把原专项混入公共估值。
            List<JSONObject> settlements = rows(group, "settlements");
            require(!settlements.isEmpty(), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            boolean corrected = settlements.stream().allMatch(row -> correction(row) != null
                    && Objects.equals(correction(row).getInteger("schemaVersion"), 2));
            require(corrected || settlements.stream().allMatch(row -> correction(row) == null)
                    && !historicalPlanner.variances(group).isEmpty(), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            require(group.getJSONArray("ownershipChanges") != null, "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            List<JSONObject> facts = scopedFacts(group);
            JSONObject calculated = replay.calculate(facts);
            if (calculated.getString("reasonCode") != null) {
                JSONObject fact = calculated.getJSONObject("fact");
                plan.issue(calculated.getString("reasonCode"), fact.get("id"), "layerConsumedAmount/poolConsumedAmount",
                        calculated.get("layerConsumedAmount"), calculated.get("poolConsumedAmount"),
                        "严格沿在线专项比例数量及层单价扣额；差额保留，禁止补修另换算法强平");
                require(false, calculated.getString("reasonCode"));
            }
            validateReferences(group);
            // 2. 以原始层和结转ID生成CAS纠正，原始入库量额及冻结分片保持不变。
            buildSettlements(group, calculated, operatorId, plan);
            buildLayers(group, calculated, operatorId, plan);
            buildPools(group, calculated, operatorId, plan);
            // 已纠正组只能零写幂等核验；后继变动不得再次覆盖成历史终态。
            require(!corrected || plan.getLayerUpdates().isEmpty() && plan.getPoolUpdates().isEmpty()
                    && plan.getPoolInserts().isEmpty() && plan.getTransitIdentityUpdates().isEmpty(), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            result.setStatus(plan.getSettlementUpdates().isEmpty() && plan.getLayerUpdates().isEmpty()
                    && plan.getPoolUpdates().isEmpty() && plan.getPoolInserts().isEmpty()
                    && plan.getTransitIdentityUpdates().isEmpty() ? 2 : 6);
            result.setReasonCode(result.getStatus() == 2 ? "ALREADY_CORRECT" : "COST_SCOPE_HISTORY_REPAIRABLE");
            JSONObject after = new JSONObject(calculated);
            after.put("settlementUpdates", plan.getSettlementUpdates());
            after.put("layerUpdates", plan.getLayerUpdates());
            after.put("poolUpdates", plan.getPoolUpdates());
            after.put("poolInserts", plan.getPoolInserts());
            if (!plan.getTransitIdentityUpdates().isEmpty()) {
                after.put("transitIdentityUpdates", plan.getTransitIdentityUpdates());
            }
            result.setAfterPayload(digestService.canonicalize(after));
        } catch (IllegalArgumentException exception) {
            if (exception.getMessage() == null || !exception.getMessage().matches("COST_[A-Z0-9_]+")) {
                throw exception;
            }
            plan.getSettlementUpdates().clear();
            plan.getLayerUpdates().clear();
            plan.getPoolUpdates().clear();
            plan.getPoolInserts().clear();
            plan.getTransitIdentityUpdates().clear();
            result.setStatus(3);
            result.setReasonCode(exception.getMessage());
            plan.issue(exception.getMessage(), result.getTargetId(), "historicalCostScope", null, null,
                    "核对原专项订单、冻结来源、范围转移及双账成本引用，整组不执行部分纠正");
        }
        plan.attachIssues();
        log.debug("历史专项完整组计划 target={} status={} settlements={} layers={}", result.getTargetId(),
                result.getStatus(), plan.getSettlementUpdates().size(), plan.getLayerUpdates().size());
        return plan;
    }

    /**
     * 用唯一原入库和真实出库覆盖全部事实，任何多源、多代或遗漏后继均拒绝。
     */
    private List<JSONObject> scopedFacts(JSONObject group) {
        Map<Long, List<JSONObject>> origins = rows(group, "origins").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("receiptMovementDetailId")));
        Map<Long, List<JSONObject>> ownerships = rows(group, "ownerships").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("receiptMovementDetailId")));
        Map<Long, List<JSONObject>> outboundFacts = rows(group, "outbounds").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("outboundId")));
        List<JSONObject> settlements = rows(group, "settlements");
        require(settlements.stream().map(row -> row.getLong("replayBatchId")).distinct().count() == 1,
                "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        List<JSONObject> facts = new ArrayList<>();
        List<JSONObject> reversals = reversalProof.reversalFacts(group);
        Map<Long, BigDecimal> reversed = new LinkedHashMap<>();
        reversals.forEach(row -> reversed.merge(row.getLong("originalReceiptMovementDetailId"),
                row.getBigDecimal("quantity"), BigDecimal::add));
        Map<Long, JSONObject> inboundScopes = new LinkedHashMap<>();
        for (JSONObject row : settlements) {
            require(row.getInteger("status") == 2 && row.getLong("replayBatchId") > 0
                    && List.of(0, 1, 4).contains(row.getInteger("settlementType")), "COST_SCOPE_HISTORY_EVENT_UNPROVEN");
            require(frozen(group, row) != null, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            identity(group, row);
            if (row.getInteger("costMethod") != 1 || row.getInteger("settlementType") != 0) {
                continue;
            }
            JSONObject origin = unique(origins, row.getLong("movementDetailId"));
            JSONObject owner = unique(ownerships, row.getLong("movementDetailId"));
            require(Objects.equals(origin.getInteger("originStatus"), 0), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            identity(group, row);
            identity(group, origin);
            identity(group, owner);
            for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
                String ownerField = field.equals("costScopeType") ? "ownershipType" : field;
                // 全量冲销已由原IBD、原流水和双账独立证明，零量归属不能冒充历史范围来源。
                require(reversed.containsKey(row.getLong("movementDetailId"))
                        || same(origin.get(field), owner.get(ownerField)), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            }
            require(same(row.get("quantity"), owner.get("originalQuantity"))
                    && owner.getBigDecimal("originalQuantity") != null
                    && same(owner.getBigDecimal("originalQuantity").subtract(
                    reversed.getOrDefault(row.getLong("movementDetailId"), BigDecimal.ZERO)), owner.get("ownershipQty")),
                    "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            List<JSONObject> matching = rows(group, "layers").stream()
                    .filter(layer -> row.getString("factKey").equals(layer.getString("sourceKey"))).toList();
            require(matching.size() == 1 && same(matching.get(0).get("originalQuantity"), row.get("quantity"))
                    && same(matching.get(0).get("originalAmount"), row.get("amount")), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            JSONObject fact = scoped(row, origin);
            fact.put("sourceAmount", row.get("amount"));
            fact.put("layerId", matching.get(0).get("id"));
            fact.put("unitCost", matching.get(0).get("unitCost"));
            require(fact.getBigDecimal("unitCost") != null && fact.getBigDecimal("unitCost").signum() >= 0,
                    "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            inboundScopes.put(row.getLong("movementDetailId"), fact);
            facts.add(fact);
        }
        require(inboundScopes.size() == rows(group, "layers").size(), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        facts.addAll(reversals);
        // 同维度调拨不新增成本事实，但收货归属及后继销售必须沿已证明的调拨链覆盖。
        List<JSONObject> transfers = transferPlanner.neutralPairs(group);
        List<JSONObject> pending = pendingTransferProof.neutralOutbounds(group);
        attachTransferScopes(group, inboundScopes, transfers, ownerships, pending);
        for (JSONObject row : settlements) {
            if (row.getInteger("costMethod") == 1 && row.getInteger("settlementType") == 1) {
                JSONObject outbound = unique(outboundFacts, row.getLong("outboundId"));
                JSONObject scope = inboundScopes.get(outbound.getLong("receiptMovementDetailId"));
                require(scope != null, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
                require(scope.get("transferInboundAt") == null || row.getDate("effectiveAt") != null
                        && !row.getDate("effectiveAt").before(scope.getDate("transferInboundAt")),
                        "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
                JSONObject owner = unique(ownerships, outbound.getLong("receiptMovementDetailId"));
                require(same(owner.get("ownershipId"), outbound.get("ownershipId")), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
                validateOutbound(group, row, outbound, unique(origins, outbound.getLong("receiptMovementDetailId")));
                facts.add(scoped(row, scope));
            }
        }
        require(facts.size() * 2 == settlements.size(), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        Map<String, List<JSONObject>> pairs = settlements.stream().collect(Collectors.groupingBy(row -> row.getString("factKey")));
        for (List<JSONObject> pair : pairs.values()) {
            require(pair.size() == 2 && pair.stream().map(row -> row.getInteger("costMethod")).distinct().count() == 2,
                    "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            for (String field : List.of("movementId", "movementDetailId", "quantity", "outboundId", "settlementType",
                    "pdId", "skuPdId", "warehouseType", "costScopeType", "orderType", "orderId", "orderLineId")) {
                require(same(pair.get(0).get(field), pair.get(1).get(field)), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            }
        }
        long outboundCount = facts.stream().filter(row -> row.getInteger("settlementType") == 1).count();
        require(outboundCount + transfers.size() + pending.size() == outboundFacts.size()
                && facts.stream().filter(row -> row.getInteger("settlementType") == 1)
                .map(row -> row.getLong("outboundId")).distinct().count() == outboundCount, "COST_SCOPE_HISTORY_EVENT_UNPROVEN");
        return facts;
    }

    /**
     * 调拨实收只继承同公共维度的原成本来源；重复、循环、数量变化和未覆盖归属继续阻塞。
     */
    private void attachTransferScopes(JSONObject group, Map<Long, JSONObject> scopes, List<JSONObject> transfers,
                                      Map<Long, List<JSONObject>> ownerships, List<JSONObject> pending) {
        Map<Long, JSONObject> byReceipt = new LinkedHashMap<>();
        Map<Long, BigDecimal> transferred = new LinkedHashMap<>();
        Long sourceBatch = rows(group, "settlements").get(0).getLong("sourceMigrationBatchId");
        for (JSONObject pair : transfers) {
            Long receipt = pair.getLong("receiptMovementDetailId");
            require(!scopes.containsKey(receipt) && byReceipt.put(receipt, pair) == null
                    && same(sourceBatch, pair.get("migrationBatchId")), "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            JSONObject owner = unique(ownerships, receipt);
            identity(group, owner);
            require(same(owner.get("ownershipType"), 0) && same(owner.get("orderType"), 0)
                    && same(owner.get("orderId"), 0) && same(owner.get("orderLineId"), 0)
                    && same(pair.get("quantity"), owner.get("originalQuantity"))
                    && same(owner.get("originalQuantity"), owner.get("ownershipQty")), "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            transferred.merge(pair.getLong("sourceReceiptMovementDetailId"), pair.getBigDecimal("quantity"), BigDecimal::add);
        }
        for (Map.Entry<Long, BigDecimal> entry : transferred.entrySet()) {
            JSONObject source = unique(ownerships, entry.getKey());
            require(source.getBigDecimal("originalQuantity") != null
                    && entry.getValue().compareTo(source.getBigDecimal("originalQuantity")) <= 0,
                    "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
        }
        for (JSONObject pair : transfers) {
            Set<Long> visited = new HashSet<>();
            JSONObject current = pair;
            while (!scopes.containsKey(current.getLong("sourceReceiptMovementDetailId"))) {
                require(visited.add(current.getLong("receiptMovementDetailId")), "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
                JSONObject previous = byReceipt.get(current.getLong("sourceReceiptMovementDetailId"));
                require(previous != null && !previous.getDate("inboundAt").after(current.getDate("outboundAt")),
                        "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
                current = previous;
            }
            JSONObject source = scopes.get(current.getLong("sourceReceiptMovementDetailId"));
            require(same(scope(source).get("costScopeType"), 0), "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            require(source.getDate("effectiveAt") != null && !source.getDate("effectiveAt").after(current.getDate("outboundAt"))
                    && (source.get("transferInboundAt") == null
                    || !source.getDate("transferInboundAt").after(current.getDate("outboundAt"))),
                    "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            JSONObject alias = new JSONObject(source);
            alias.put("transferInboundAt", pair.get("inboundAt"));
            scopes.put(pair.getLong("receiptMovementDetailId"), alias);
        }
        require(scopes.keySet().equals(ownerships.keySet()), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        for (JSONObject outbound : pending) {
            JSONObject source = scopes.get(outbound.getLong("sourceReceiptMovementDetailId"));
            require(source != null && same(sourceBatch, outbound.get("migrationBatchId"))
                    && same(scope(source).get("costScopeType"), 0)
                    && source.getDate("effectiveAt") != null && outbound.getDate("outboundAt") != null
                    && !source.getDate("effectiveAt").after(outbound.getDate("outboundAt"))
                    && (source.get("transferInboundAt") == null
                    || !source.getDate("transferInboundAt").after(outbound.getDate("outboundAt"))),
                    "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
        }
        if (!transfers.isEmpty() || !pending.isEmpty()) {
            // 调出和调入后的销售均占用各自真实归属，不能只校验每条调拨而漏掉合计超出原量。
            Map<Long, BigDecimal> used = new LinkedHashMap<>();
            for (JSONObject outbound : rows(group, "outbounds")) {
                require(outbound.getBigDecimal("quantity") != null && outbound.getBigDecimal("quantity").signum() > 0,
                        "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
                used.merge(outbound.getLong("receiptMovementDetailId"), outbound.getBigDecimal("quantity"), BigDecimal::add);
            }
            for (Map.Entry<Long, BigDecimal> entry : used.entrySet()) {
                require(entry.getValue().compareTo(unique(ownerships, entry.getKey()).getBigDecimal("originalQuantity")) <= 0,
                        "COST_SCOPE_HISTORY_TRANSFER_UNPROVEN");
            }
        }
    }

    /**
     * 同时绑定旧OBD、冻结IBD与现行真实出库，不按当前占用订单猜测来源。
     */
    private void validateOutbound(JSONObject group, JSONObject row, JSONObject outbound, JSONObject origin) {
        require(Objects.equals(outbound.getInteger("actionType"), 9)
                && same(outbound.get("migrationBatchId"), row.get("sourceMigrationBatchId"))
                && "wms_inv_obd_record".equals(outbound.getString("sourceTable")), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        for (String field : List.of("movementId", "movementDetailId", "quantity", "pdId", "skuPdId", "warehouseType")) {
            require(same(row.get(field), outbound.get(field)), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        }
        List<JSONObject> sources = rows(group, "historicalOutbounds").stream()
                .filter(source -> same(source.get("obdId"), outbound.get("sourcePrimaryKey"))).toList();
        require(sources.size() == 1, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        JSONObject source = sources.get(0);
        for (String field : List.of("tenantId", "orgId", "pdId", "skuPdId")) {
            require(same(source.get(field), group.get(field)), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        }
        require(same(source.get("ibdId"), origin.get("legacyIbdId")) && same(source.get("quantity"), row.get("quantity"))
                && row.getString("settlementOrderKey").startsWith("wms_inv_obd_record:" + source.get("obdId") + ":"),
                "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        if (source.getLongValue("frzId") > 0) {
            require(same(source.get("frozenIbdId"), source.get("ibdId")), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            for (String field : List.of("TenantId", "OrgId", "PdId", "SkuPdId")) {
                String actual = Character.toLowerCase(field.charAt(0)) + field.substring(1);
                require(same(source.get("frozen" + field), group.get(actual)), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
            }
        }
    }

    /**
     * 真实出库锚定双账原引用，仅允许本组织或历史双零范围。
     */
    private void validateReferences(JSONObject group) {
        require(group.getJSONArray("costReferences") != null, "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
        Map<Long, List<JSONObject>> references = rows(group, "costReferences").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("settlementId")));
        for (JSONObject row : rows(group, "settlements")) {
            if (row.getInteger("settlementType") != 1) {
                continue;
            }
            List<JSONObject> values = references.getOrDefault(row.getLong("id"), List.of());
            require(values.size() == 1, "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
            JSONObject reference = values.get(0);
            identity(group, reference);
            require(Objects.equals(reference.getInteger("status"), 1), "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
            for (String field : List.of("outboundId", "movementId", "movementDetailId", "costMethod", "costResultVersion", "quantity")) {
                require(same(reference.get(field), row.get(field)), "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
            }
            require(same(reference.get("amount"), row.get("amount")) && reference.getBigDecimal("unitCost") != null
                    && reference.getBigDecimal("unitCost").signum() >= 0, "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
            // 原单位成本可能已有历史舍入差，但必须原值绑定CAS；不得用单位价反乘取代原金额。
            if (correction(row) != null) {
                require(same(reference.get("referenceTenantId"), group.get("tenantId"))
                        && same(reference.get("referenceOrgId"), group.get("orgId")), "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
            }
            require(same(reference.get("referenceTenantId"), 0) && same(reference.get("referenceOrgId"), 0)
                    || same(reference.get("referenceTenantId"), group.get("tenantId"))
                    && same(reference.get("referenceOrgId"), group.get("orgId")), "COST_SCOPE_HISTORY_REFERENCE_UNPROVEN");
        }
    }

    /**
     * 公共算法同样必须先证明远端引用存在；零范围只有真实出库身份相符才可修正。
     *
     * @param group 完整原组
     * @return 引用是否完整且唯一
     */
    public boolean referencesProven(JSONObject group) {
        try {
            validateReferences(group);
            return true;
        } catch (IllegalArgumentException exception) {
            if (!"COST_SCOPE_HISTORY_REFERENCE_UNPROVEN".equals(exception.getMessage())) {
                throw exception;
            }
            return false;
        }
    }

    /**
     * 保留冻结原文与原业务金额，追加范围订正及真实层消费证明。
     */
    private void buildSettlements(JSONObject group, JSONObject calculated, Long operator, MigrationCostRepairPlan plan) {
        Map<String, JSONObject> results = rows(calculated, "results").stream()
                .collect(Collectors.toMap(row -> row.getString("factKey"), Function.identity()));
        for (JSONObject source : rows(group, "settlements")) {
            JSONObject target = results.get(source.getString("factKey"));
            require(target != null, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            BigDecimal amount = target.getBigDecimal(source.getInteger("costMethod") == 1 ? "fifoAmount" : "mwamAmount");
            JSONObject prior = correction(source);
            if (prior != null) {
                require(same(source.get("amount"), amount) && sameScope(source, target)
                        && digestService.digest(prior.get("consumptions")).equals(digestService.digest(target.get("consumptions"))),
                        "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
                if (source.getInteger("costMethod") == 1 && source.getInteger("settlementType") == 1) {
                    MigrationCostRepairPlan proof = new MigrationCostRepairPlan();
                    JSONObject snapshot = JSONObject.of("target", withIdentity(group, source), "frozenResults", group.get("frozenResults"));
                    consumptionProof(snapshot, rows(target, "consumptions"), operator, proof);
                    require(proof.getResult().getStatus() == 2, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
                }
                continue;
            }
            JSONObject original = JSON.parseObject(frozen(group, source).getString("result"));
            JSONObject correction = new JSONObject();
            correction.put("schemaVersion", 2);
            correction.put("settlementId", source.get("id"));
            correction.put("sourceResultDigest", original.get("resultDigest"));
            correction.put("inputDigest", plan.getResult().getEvidenceDigest());
            correction.put("originalAmount", source.get("amount"));
            correction.put("algorithmAmount", amount);
            correction.put("originalVariance", source.get("costVarianceAmount"));
            correction.put("algorithmAmountDifference", amount.subtract(source.getBigDecimal("amount")));
            correction.put("originalScope", scope(source));
            correction.put("targetScope", scope(target));
            correction.put("consumptions", target.get("consumptions"));
            correction.put("layerConsumedAmount", target.get("layerConsumedAmount"));
            correction.put("layerConsumptionDifference", target.get("layerConsumptionDifference"));
            correction.put("correctionDigest", digestService.digest(correction));
            JSONObject payload = JSON.parseObject(source.getString("payload"));
            payload.remove(InventoryCostConsumptionEvidenceService.PROOF_FIELD);
            payload.put(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD, correction);
            JSONObject corrected = scoped(source, target);
            corrected.put("amount", amount);
            corrected.put("payload", payload.toJSONString());
            if (source.getInteger("costMethod") == 1 && source.getInteger("settlementType") == 1) {
                MigrationCostRepairPlan proof = new MigrationCostRepairPlan();
                JSONObject snapshot = JSONObject.of("target", withIdentity(group, corrected), "frozenResults", group.get("frozenResults"));
                consumptionProof(snapshot, rows(target, "consumptions"), operator, proof);
                require(proof.getEvidenceUpdates().size() == 1, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
                payload = JSON.parseObject(String.valueOf(proof.getEvidenceUpdates().get(0).get("newPayload")));
            }
            JSONObject update = new JSONObject(source);
            update.put("oldVersion", source.get("version"));
            update.put("oldAmount", source.get("amount"));
            update.put("newAmount", amount);
            // 业务展示差异不等于重估差异；未核完整单据审计前保留原字段语义，算法差额独立存证。
            update.put("newVariance", source.get("costVarianceAmount"));
            update.put("oldPayload", source.getString("payload"));
            update.put("newPayload", payload.toJSONString());
            update.put("operatorId", operator);
            newScope(update, target);
            plan.getSettlementUpdates().add(update);
        }
    }

    /**
     * 把明确的历史证据缺口转换为整组阻塞，格式或程序错误仍向外抛出。
     */
    private void consumptionProof(JSONObject snapshot, List<JSONObject> consumptions, Long operator, MigrationCostRepairPlan plan) {
        try {
            proofPlanner.plan(snapshot, consumptions, operator, plan);
        } catch (IllegalArgumentException exception) {
            if (exception.getMessage() == null || !exception.getMessage().matches("HISTORICAL_[A-Z0-9_]+")) {
                throw exception;
            }
            throw new IllegalArgumentException("COST_SCOPE_HISTORY_SOURCE_UNPROVEN", exception);
        }
    }

    /**
     * 保留原层ID及原始入库量额，完整组守恒校正范围和消费终态。
     */
    private void buildLayers(JSONObject group, JSONObject calculated, Long operator, MigrationCostRepairPlan plan) {
        Map<Long, JSONObject> expected = rows(calculated, "layers").stream()
                .collect(Collectors.toMap(row -> row.getLong("layerId"), Function.identity()));
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal oldQuantity = BigDecimal.ZERO;
        for (JSONObject source : rows(group, "layers")) {
            JSONObject target = expected.get(source.getLong("id"));
            require(target != null, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
            identity(group, source);
            quantity = quantity.add(target.getBigDecimal("quantity"));
            oldQuantity = oldQuantity.add(source.getBigDecimal("quantity"));
            if (sameScope(source, target) && same(source.get("quantity"), target.get("quantity"))
                    && same(source.get("amount"), target.get("amount"))) {
                continue;
            }
            JSONObject update = new JSONObject(source);
            update.put("oldVersion", source.get("version"));
            update.put("oldQuantity", source.get("quantity"));
            update.put("oldAmount", source.get("amount"));
            update.put("newQuantity", target.get("quantity"));
            update.put("newAmount", target.get("amount"));
            update.put("operatorId", operator);
            newScope(update, target);
            plan.getLayerUpdates().add(update);
        }
        require(quantity.compareTo(oldQuantity) == 0, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
    }

    /**
     * 重建各历史订单的双账池，逻辑删除占位或范围歧义不允许插入。
     */
    private void buildPools(JSONObject group, JSONObject calculated, Long operator, MigrationCostRepairPlan plan) {
        List<JSONObject> pools = rows(group, "pools");
        require(pools.stream().allMatch(row -> row.getString("currency") != null)
                && pools.stream().map(row -> row.getString("currency")).distinct().count() == 1
                && rows(group, "layers").stream().allMatch(row -> same(group.get("pdId"), row.get("pdId"))
                && pools.get(0).getString("currency").equals(row.getString("currency"))),
                "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        Map<String, JSONObject> targets = rows(calculated, "pools").stream()
                .collect(Collectors.toMap(replay::scopeKey, Function.identity()));
        targets.putIfAbsent("0:0:0:0", zeroPublicPool());
        require(pools.stream().allMatch(row -> targets.containsKey(replay.scopeKey(row))), "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
        for (JSONObject target : targets.values()) {
            for (int method = 0; method <= 1; method++) {
                int selected = method;
                List<JSONObject> matching = pools.stream().filter(row -> row.getInteger("costMethod") == selected
                        && sameScope(row, target)).toList();
                require(matching.size() <= 1, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
                BigDecimal amount = target.getBigDecimal(method == 1 ? "fifoAmount" : "mwamAmount");
                if (matching.isEmpty()) {
                    require(target.getInteger("costScopeType") == 1, "COST_SCOPE_HISTORY_BASELINE_CONFLICT");
                    require(rows(group, "deletedPools").stream().noneMatch(row -> sameScope(row, target)
                            && Objects.equals(row.getInteger("costMethod"), selected)), "COST_SCOPE_HISTORY_POOL_KEY_OCCUPIED");
                    JSONObject template = pools.stream().filter(row -> row.getInteger("costMethod") == selected
                            && row.getInteger("costScopeType") == 0).findFirst().orElseThrow(
                                    () -> new IllegalArgumentException("COST_SCOPE_HISTORY_BASELINE_CONFLICT"));
                    // 新池ID用于页计划与插入后验后绑定，必须在批量落库前生成；不参与跨库命令摘要。
                    JSONObject insert = scoped(template, target);
                    insert.put("newId", IdWorker.getId());
                    insert.put("sourceId", template.get("id"));
                    insert.put("sourceVersion", template.get("version"));
                    insert.put("quantity", target.get("quantity"));
                    insert.put("amount", amount);
                    insert.put("operatorId", operator);
                    plan.getPoolInserts().add(insert);
                } else {
                    JSONObject source = matching.get(0);
                    if (!same(source.get("quantity"), target.get("quantity")) || !same(source.get("amount"), amount)) {
                        JSONObject update = new JSONObject(source);
                        update.put("oldVersion", source.get("version"));
                        update.put("oldQuantity", source.get("quantity"));
                        update.put("oldAmount", source.get("amount"));
                        update.put("newQuantity", target.get("quantity"));
                        update.put("newAmount", amount);
                        update.put("operatorId", operator);
                        plan.getPoolUpdates().add(update);
                    }
                }
            }
        }
    }

    private JSONObject zeroPublicPool() {
        JSONObject result = JSONObject.of("quantity", BigDecimal.ZERO, "fifoAmount", BigDecimal.ZERO, "mwamAmount", BigDecimal.ZERO);
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            result.put(field, 0);
        }
        return result;
    }

    private JSONObject frozen(JSONObject group, JSONObject row) {
        return proofPlanner.frozenResult(JSONObject.of("target", withIdentity(group, row), "frozenResults", group.get("frozenResults")));
    }

    private JSONObject withIdentity(JSONObject group, JSONObject row) {
        JSONObject value = new JSONObject(row);
        value.put("tenantId", group.get("tenantId"));
        value.put("orgId", group.get("orgId"));
        return value;
    }

    private JSONObject correction(JSONObject row) {
        return JSON.parseObject(row.getString("payload")).getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
    }

    private JSONObject unique(Map<Long, List<JSONObject>> rows, Long id) {
        List<JSONObject> values = rows.getOrDefault(id, List.of());
        require(values.size() == 1, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        return values.get(0);
    }

    private void identity(JSONObject group, JSONObject row) {
        for (String field : List.of("pdId", "skuPdId", "warehouseType")) {
            require(same(group.get(field), row.get(field)), "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        }
    }

    private JSONObject scoped(JSONObject row, JSONObject target) {
        JSONObject result = new JSONObject(row);
        result.putAll(scope(target));
        return result;
    }

    /**
     * 公共必须全零，专项必须有完整真实订单三元组。
     */
    private JSONObject scope(JSONObject row) {
        JSONObject result = new JSONObject();
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            result.put(field, row.get(field));
        }
        require(same(result.get("costScopeType"), 0) && same(result.get("orderType"), 0)
                && same(result.get("orderId"), 0) && same(result.get("orderLineId"), 0)
                || same(result.get("costScopeType"), 1) && result.getIntValue("orderType") > 0
                && result.getLongValue("orderId") > 0 && result.getLongValue("orderLineId") > 0,
                "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        return result;
    }

    private boolean sameScope(JSONObject left, JSONObject right) {
        return replay.scopeKey(left).equals(replay.scopeKey(right));
    }

    private void newScope(JSONObject update, JSONObject target) {
        scope(target).forEach((field, value) -> update.put("new" + Character.toUpperCase(field.charAt(0)) + field.substring(1), value));
    }

    private boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }

    private List<JSONObject> rows(JSONObject group, String field) {
        require(group.getJSONArray(field) != null, "COST_SCOPE_HISTORY_SOURCE_UNPROVEN");
        return group.getJSONArray(field).toJavaList(JSONObject.class);
    }

    private void require(boolean value, String code) {
        if (!value) {
            throw new IllegalArgumentException(code);
        }
    }
}
