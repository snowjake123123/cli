package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 专项成本整组补差纯计算；FIFO 与 MWAM 分别守恒，来源不足整组零写入。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationSpecialCostRepairPlanner {
    private final MigrationDigestService digestService;
    @Resource
    private MigrationHistoricalValuationPlanner historicalValuationPlanner;
    @Resource
    private MigrationHistoricalTransferCostPlanner historicalTransferPlanner;
    @Resource
    private MigrationHistoricalScopeCostPlanner historicalScopePlanner;

    /**
     * 从事实快照生成全组计划，不访问数据库、不使用 Saga 推测需求。
     *
     * @param group      组身份、归属、收发、层、池、结转完整快照
     * @param operatorId 操作人
     * @param billIds    选定订单；空表示当前SKU源组全部订单
     * @return 全组原子计划及审计
     */
    public MigrationCostRepairPlan plan(JSONObject group, Long operatorId, List<Long> billIds) {
        // 通用补修只消费当前环境的完整事实，特定事故的离线日志不作为自动恢复依据。
        MigrationCostRepairPlan plan = new MigrationCostRepairPlan();
        InventoryRepairItemRespDto result = plan.getResult();
        result.setTargetId(group.getLong("targetId"));
        result.setStep(1);
        result.setStatus(3);
        result.setUpdatedRows(0);
        result.setBeforePayload(digestService.canonicalize(group));
        result.setEvidenceDigest(digestService.digest(group));
        try {
            // 1. 全量真实收发与成对完成结转确定需求，按完整订单身份聚合。
            group = JSON.parseObject(group.toJSONString());
            if (Boolean.TRUE.equals(group.getBoolean("ownershipSourceMissing"))) {
                plan.issue("COST_OWNERSHIP_RECEIPT_SOURCE_MISSING", group.get("targetId"), "warehouseType", null, null,
                        "核查归属指向的真实实收及仓别，不能按当前余额猜测");
            }
            Map<String, JSONObject> needs = demands(group, plan);
            List<JSONObject> layers = rows(group, "layers");
            List<JSONObject> pools = rows(group, "pools");
            Long productId = group.getLong("pdId");
            for (JSONObject row : Stream.concat(layers.stream(), pools.stream()).toList()) {
                if (!Objects.equals(row.getLong("pdId"), productId)) {
                    plan.issue("COST_PRODUCT_IDENTITY_CONFLICT", row.get("id"), "pdId", productId, row.get("pdId"),
                            "核对同SKU该层或池与归属的产品身份");
                }
            }
            Map<String, BigDecimal> variances = group.getJSONArray("frozenResults") == null
                    || group.getJSONArray("frozenResults").isEmpty() ? Map.of()
                    : historicalValuationPlanner.variances(group);
            boolean correctedHistory = rows(group, "settlements").stream().map(row -> JSON.parseObject(row.getString("payload")))
                    .filter(Objects::nonNull).map(row -> row.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD))
                    .anyMatch(row -> row != null && Objects.equals(row.getInteger("schemaVersion"), 2));
            if (correctedHistory && variances.isEmpty()) {
                plan.issue("COST_SCOPE_HISTORY_BASELINE_CONFLICT", group.get("targetId"), "algorithmValuationCorrection", null, null,
                        "已订正历史须逐层消费、原冻结来源和当前双池完整证明，不能因终态金额相等跳过证据校验");
            }
            if (correctedHistory && !variances.isEmpty()) {
                // 原签名只是证据身份；仍须全量真实收发按在线算法重新演算，不能认可自行重签的假终态。
                MigrationCostRepairPlan checked = historicalScopePlanner.plan(group, operatorId);
                if (!Objects.equals(checked.getResult().getStatus(), 2)
                        || !checked.getSettlementUpdates().isEmpty() || !checked.getLayerUpdates().isEmpty()
                        || !checked.getPoolUpdates().isEmpty() || !checked.getPoolInserts().isEmpty()) {
                    plan.issue("COST_SCOPE_HISTORY_BASELINE_CONFLICT", group.get("targetId"), "correctedHistoricalReplay",
                            "ALREADY_CORRECT", checked.getResult().getReasonCode(),
                            "已订正来源组须按真实收发重算消费、层和双池，验真失败不得按当前余额拆转");
                }
            }
            boolean historicalPublicPool = !variances.isEmpty()
                    && rows(group, "settlements").stream().allMatch(row -> "0:0:0:0".equals(key(row)));
            if (historicalPublicPool) {
                needs = pooledNeeds(needs);
            }
            validateLedgers(group, variances, plan);
            validateOriginLayers(group, layers, plan, historicalPublicPool);
            if (correctedHistory && !variances.isEmpty()) {
                validateCorrectedNeeds(needs, layers, pools, plan);
            }
            if (!plan.getIssues().isEmpty()) {
                plan.issue("DEPENDENT_CHECK_NOT_RUN", group.get("targetId"), "splitPlan", null, null,
                        "净需求或账本证据异常，未计算专项拆转，整组零写入");
                fail(plan.getIssues().get(0).getString("code"));
            }
            // 2. 先整体判断公共保留需求及来源量额，再在内存推进所有拆转。
            if (!correctedHistory) {
                buildPlan(needs, layers, pools, plan, operatorId, billIds);
            }
            result.setStatus(plan.getLayerInserts().isEmpty() ? 2 : 6);
            result.setReasonCode(result.getStatus() == 2 ? "ALREADY_CORRECT" : "SPECIAL_COST_GAP");
            if (result.getStatus() == 6) {
                for (JSONObject need : needs.values()) {
                    if (number(need, "gap").signum() > 0 && (billIds == null || billIds.isEmpty()
                            || billIds.contains(need.getLong("orderId")))) {
                        plan.issue("SPECIAL_COST_GAP", need.get("orderId"), "quantity",
                                number(need, "quantity").subtract(number(need, "gap")), need.get("quantity"),
                                "按已验证公共来源补齐该专项净需求差额，FIFO与MWAM分别守恒");
                    }
                }
            }
            result.setAfterPayload(JSON.toJSONString(Map.of("needs", needs, "historicalValuationVariances", variances,
                    "layerUpdates", plan.getLayerUpdates(),
                    "layerInserts", plan.getLayerInserts(), "poolUpdates", plan.getPoolUpdates(),
                    "poolInserts", plan.getPoolInserts())));
        } catch (IllegalArgumentException exception) {
            // 数据格式或程序异常属于执行未知，不能伪装成已确定的业务证据阻塞。
            if (exception.getMessage() == null || !exception.getMessage().matches("COST_[A-Z0-9_]+")) {
                throw exception;
            }
            // 整组计划失败时不能保留已经计算的部分写入。
            plan.getLayerUpdates().clear();
            plan.getLayerInserts().clear();
            plan.getPoolUpdates().clear();
            plan.getPoolInserts().clear();
            if (plan.getIssues().isEmpty()) {
                plan.issue(exception.getMessage(), group.get("targetId"), "costPlan", group, null,
                        "核对原来源、需求及双账守恒，不执行部分拆转");
            }
            result.setReasonCode(exception.getMessage());
            result.setAfterPayload(result.getBeforePayload());
        }
        plan.attachIssues();
        log.debug("成本来源整组计划完成，target={}，status={}，issues={}，layerInserts={}",
                result.getTargetId(), result.getStatus(), plan.getIssues().size(), plan.getLayerInserts().size());
        return plan;
    }

    /**
     * 已签专项比例消费按完整订单范围核净需求；物理实收余量不能冒充比例计价层余量。
     * 已纠正账只验真，不依据当前余额再次拆转覆盖历史终态。
     */
    private void validateCorrectedNeeds(Map<String, JSONObject> needs, List<JSONObject> layers,
                                        List<JSONObject> pools, MigrationCostRepairPlan plan) {
        Map<String, BigDecimal> quantities = new LinkedHashMap<>();
        needs.values().forEach(row -> quantities.merge(key(row), number(row, "quantity"), BigDecimal::add));
        Stream.concat(layers.stream(), pools.stream()).forEach(row -> quantities.putIfAbsent(key(row), BigDecimal.ZERO));
        for (Map.Entry<String, BigDecimal> entry : quantities.entrySet()) {
            BigDecimal actual = sum(layers.stream().filter(row -> key(row).equals(entry.getKey())).toList(), "quantity");
            List<JSONObject> matching = pools.stream().filter(row -> key(row).equals(entry.getKey())).toList();
            if (entry.getValue().compareTo(actual) != 0 || matching.size() != 2
                    || matching.stream().anyMatch(row -> number(row, "quantity").compareTo(entry.getValue()) != 0)) {
                plan.issue("COST_SPECIAL_DUAL_POOL_MISMATCH", plan.getResult().getTargetId(), "correctedScopeNetQuantity",
                        entry.getValue(), JSONObject.of("scope", entry.getKey(), "layerQuantity", actual, "pools", matching),
                        "核对已订正订单范围的物理净需求、成本层及双池总量，禁止按单条实收成本余量补造拆转");
            }
        }
    }

    /**
     * 已证明的原公共成本账按目标成本维度拆转；实物需求逐实收保留，不把成本层冒充实物来源。
     */
    private Map<String, JSONObject> pooledNeeds(Map<String, JSONObject> needs) {
        Map<String, JSONObject> grouped = new LinkedHashMap<>();
        for (JSONObject need : needs.values()) {
            JSONObject target = grouped.computeIfAbsent(key(need), ignored -> {
                JSONObject row = new JSONObject(need);
                row.remove("receiptMovementDetailId");
                row.remove("legacyIbdId");
                row.put("quantity", BigDecimal.ZERO);
                row.put("historicalPublicCostPoolProven", true);
                row.put("physicalReceiptNeeds", new ArrayList<JSONObject>());
                return row;
            });
            target.put("quantity", number(target, "quantity").add(number(need, "quantity")));
            target.getJSONArray("physicalReceiptNeeds").add(new JSONObject(need));
        }
        return grouped;
    }

    private Map<String, JSONObject> demands(JSONObject group, MigrationCostRepairPlan plan) {
        Map<String, JSONObject> needs = new LinkedHashMap<>();
        Map<Long, JSONObject> ownerships = new LinkedHashMap<>();
        for (JSONObject raw : rows(group, "ownerships")) {
            JSONObject ownership = normalizedOwnership(group, raw, plan);
            if (ownership.getInteger("warehouseType") == null && ownership.containsKey("warehouseType")) {
                plan.issue("COST_OWNERSHIP_RECEIPT_SOURCE_MISSING", ownership.get("ownershipId"), "warehouseType",
                        ownership.get("warehouseType"), null, "核实归属指向的真实实收与仓别");
            }
            if (!Objects.equals(ownership.getLong("pdId"), group.getLong("pdId"))) {
                plan.issue("COST_PRODUCT_IDENTITY_CONFLICT", ownership.get("ownershipId"), "pdId",
                        group.get("pdId"), ownership.get("pdId"), "核实归属产品身份，禁止同SKU跨产品借量");
            }
            BigDecimal quantity = number(ownership, "ownershipQty");
            if (quantity.signum() < 0) {
                plan.issue("COST_OWNERSHIP_QUANTITY_INVALID", ownership.get("ownershipId"), "ownershipQty",
                        ownership.get("ownershipQty"), null, "核实生命周期归属量，负值不能参与成本净需求");
            }
            JSONObject need = needs.computeIfAbsent(sourceKey(ownership), ignored -> newNeed(ownership));
            need.put("quantity", number(need, "quantity").add(quantity));
            ownerships.put(ownership.getLong("ownershipId"), ownership);
        }
        List<JSONObject> settlements = rows(group, "settlements");
        Map<Long, BigDecimal> net = new LinkedHashMap<>();
        Map<Long, BigDecimal> costed = new LinkedHashMap<>();
        List<JSONObject> outboundFacts = rows(group, "outbounds");
        Map<Long, BigDecimal> reversed = new LinkedHashMap<>();
        Map<Long, Long> factCounts = outboundFacts.stream().collect(Collectors.groupingBy(
                row -> row.getLong("outboundId"), Collectors.counting()));
        for (JSONObject outbound : outboundFacts) {
            if (factCounts.get(outbound.getLong("outboundId")) != 1) {
                plan.issue("COST_OUTBOUND_OWNERSHIP_EVIDENCE_MISSING", outbound.get("outboundId"), "migrationOrigins",
                        1, factCounts.get(outbound.getLong("outboundId")), "真实出库或有效迁移映射不唯一，禁止择一后重复累计");
            }
        }
        for (JSONObject outbound : outboundFacts) {
            if (!validateOutboundFact(ownerships, outboundFacts, settlements, outbound, plan, reversed)) {
                continue;
            }
            JSONObject ownership = ownerships.get(outbound.getLong("ownershipId"));
            BigDecimal quantity = number(outbound, "quantity");
            boolean reverse = outbound.getInteger("actionType") == 10;
            BigDecimal signed = reverse ? quantity.negate() : quantity;
            net.merge(ownership.getLong("ownershipId"), signed, BigDecimal::add);
            List<JSONObject> completed = settlements.stream().filter(row -> Objects.equals(
                    row.getLong("outboundId"), outbound.getLong("outboundId"))).toList();
            // 任一半完成、重复或两个方法量不一致都不能按完全未结转重新补量。
            if (!completed.isEmpty()) {
                costed.merge(ownership.getLong("ownershipId"), signed, BigDecimal::add);
            }
        }
        if (!plan.getIssues().isEmpty()) {
            plan.issue("DEPENDENT_CHECK_NOT_RUN", group.get("targetId"), "netDemand", null, null,
                    "归属、收发或成对结转证据不完整，未用部分事实计算净需求");
            return needs;
        }
        Map<Long, BigDecimal> neutral = group.getJSONArray("transferPairs") == null
                || group.getJSONArray("transferPairs").isEmpty() ? Map.of() : historicalTransferPlanner.neutralQuantities(group);
        for (JSONObject ownership : ownerships.values()) {
            Long id = ownership.getLong("ownershipId");
            BigDecimal actual = net.getOrDefault(id, BigDecimal.ZERO);
            // 已证明的同维度调拨不进入成本账，两端真实库存已转移，不应再为其补一次成本需求。
            BigDecimal settled = costed.getOrDefault(id, BigDecimal.ZERO).add(neutral.getOrDefault(id, BigDecimal.ZERO));
            BigDecimal original = number(ownership, "ownershipQty");
            if (actual.signum() < 0 || actual.compareTo(original) > 0) {
                plan.issue("COST_OUTBOUND_NET_QUANTITY_CONFLICT", id, "outboundNetQuantity", original, actual,
                        "核实正向与逆向收发净量是否处于生命周期归属量内");
            }
            if (settled.signum() < 0 || settled.compareTo(actual) > 0) {
                plan.issue("COST_OUTBOUND_NET_QUANTITY_CONFLICT", id, "settledNetQuantity", actual, settled,
                        "核实已完成双方法结转净量是否处于真实出库净量内");
            }
            // 未履约净需求 + 真实未结转出库 = 生命周期归属量 - 已完成结转净量。
            JSONObject need = needs.get(sourceKey(ownership));
            need.put("quantity", number(need, "quantity").subtract(settled));
        }
        return needs;
    }

    /**
     * 逐出库独立校验直接归属、逆向原单和全部结转，不因上一行异常漏掉其他来源。
     */
    private boolean validateOutboundFact(Map<Long, JSONObject> ownerships, List<JSONObject> facts,
                                         List<JSONObject> settlements, JSONObject outbound,
                                         MigrationCostRepairPlan plan, Map<Long, BigDecimal> reversed) {
        int before = plan.getIssues().size();
        JSONObject ownership = ownerships.get(outbound.getLong("ownershipId"));
        if (ownership == null) {
            plan.issue("COST_OUTBOUND_OWNERSHIP_EVIDENCE_MISSING", outbound.get("outboundId"), "ownershipId",
                    outbound.get("ownershipId"), null, "补齐出库直接归属，禁止按当前余额猜来源");
        }
        if (!positive(outbound, "movementId") || !positive(outbound, "movementDetailId")) {
            plan.issue("COST_OUTBOUND_OWNERSHIP_EVIDENCE_MISSING", outbound.get("outboundId"), "movementChain",
                    outbound.get("movementId"), outbound.get("movementDetailId"), "真实出库创建流水或明细缺失，不能隐藏该出库后少计需求");
        }
        if (ownership != null) {
            for (String field : List.of("pdId", "skuPdId", "warehouseType")) {
                if (!sameValue(ownership.get(field), outbound.get(field))) {
                    plan.issue("COST_OUTBOUND_OWNERSHIP_EVIDENCE_MISSING", outbound.get("outboundId"), field,
                            ownership.get(field), outbound.get(field), "出库与直接归属的产品及仓别身份必须一致");
                }
            }
        }
        Integer action = outbound.getInteger("actionType");
        if (action == null || !List.of(9, 10).contains(action)) {
            plan.issue("COST_OUTBOUND_OWNERSHIP_EVIDENCE_MISSING", outbound.get("outboundId"), "actionType",
                    action, List.of(9, 10), "核实出库或逆出库动作类型");
        }
        BigDecimal quantity = number(outbound, "quantity");
        if (quantity.signum() <= 0) {
            plan.issue("COST_OUTBOUND_QUANTITY_INVALID", outbound.get("outboundId"), "quantity",
                    outbound.get("quantity"), null, "核实原始正数出库量，不用零或负数抵消其他来源");
        }
        if (Objects.equals(action, 10)) {
            List<JSONObject> originals = facts.stream().filter(row -> Objects.equals(row.getLong("outboundId"),
                    outbound.getLong("originalOutboundId")) && Objects.equals(row.getInteger("actionType"), 9)
                    && Objects.equals(row.getLong("ownershipId"), outbound.getLong("ownershipId"))).toList();
            if (originals.size() != 1) {
                plan.issue("COST_REVERSE_ORIGINAL_FACT_CONFLICT", outbound.get("outboundId"), "originalOutboundId",
                        outbound.get("originalOutboundId"), originals.stream().map(row -> row.get("outboundId")).toList(),
                        "补齐唯一同归属正向出库，未据缺失原单判断逆向净量");
            }
            BigDecimal total = quantity.signum() > 0
                    ? reversed.merge(outbound.getLong("originalOutboundId"), quantity, BigDecimal::add) : BigDecimal.ZERO;
            if (originals.size() == 1 && total.compareTo(number(originals.get(0), "quantity")) > 0) {
                plan.issue("COST_REVERSE_ORIGINAL_FACT_CONFLICT", outbound.get("outboundId"), "reverseQuantity",
                        originals.get(0).get("quantity"), total, "逆向累计不能超过原正向数量");
            }
        }
        List<JSONObject> completed = settlements.stream().filter(row -> Objects.equals(
                row.getLong("outboundId"), outbound.getLong("outboundId"))).toList();
        validateSettlementPair(plan, outbound, ownership, completed);
        return plan.getIssues().size() == before;
    }

    private void validateSettlementPair(MigrationCostRepairPlan plan, JSONObject outbound, JSONObject ownership,
                                        List<JSONObject> completed) {
        if (completed.isEmpty()) {
            return;
        }
        if (completed.size() != 2 || completed.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2) {
            plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", outbound.get("outboundId"), "costMethods",
                    List.of(0, 1), completed.stream().map(row -> row.get("costMethod")).toList(), "两个成本方法必须唯一成对完成");
        }
        boolean legacyPublicPair = provenLegacyPublicPair(outbound, completed);
        for (JSONObject row : completed) {
            for (String field : List.of("factKey", "settlementOrderKey", "costResultVersion", "replayBatchId")) {
                if (!sameValue(completed.get(0).get(field), row.get(field))) {
                    plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), field,
                            completed.get(0).get(field), row.get(field), "双方法必须来自同一事实、操作与结果代，禁止拼接两代单账");
                }
            }
            // 结转必须属于本次真实出库链，旧代同SKU双账不能参与当前已结转需求。
            for (String field : List.of("pdId", "skuPdId", "warehouseType", "movementId", "movementDetailId")) {
                if (outbound.get(field) == null || !sameValue(outbound.get(field), row.get(field))) {
                    plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), field,
                            outbound.get(field), row.get(field), "原结转须精确匹配当前真实出库产品、仓别与完整流水身份");
                }
            }
            if (Objects.equals(outbound.getInteger("actionType"), 9)
                    && !Objects.equals(row.getInteger("settlementType"), 1)) {
                plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), "settlementType",
                        1, row.get("settlementType"), "正向出库仅能匹配原出库结转，不能借其他类型双账抵扣需求");
            }
            if (row.getInteger("costMethod") == null || !List.of(0, 1).contains(row.getInteger("costMethod"))) {
                plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), "costMethod", List.of(0, 1),
                        row.get("costMethod"), "仅接受实际FIFO与MWAM方法，不将其他编码当成双方法完成");
            }
            if (!Objects.equals(row.getInteger("status"), 2)) {
                plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), "status", 2, row.get("status"),
                        "核实原结转状态，半完成不能当完全未结转补量");
            }
            if (number(row, "quantity").compareTo(number(outbound, "quantity")) != 0) {
                plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), "quantity",
                        outbound.get("quantity"), row.get("quantity"), "核实该方法结转数量与真实出库一致");
            }
            if (ownership != null && !key(row).equals(key(ownership)) && !legacyPublicPair) {
                for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
                    Object expected = ownership.get(field);
                    if (!Objects.equals(String.valueOf(expected), String.valueOf(row.get(field)))) {
                        plan.issue("COST_OUTBOUND_SETTLEMENT_PAIR_CONFLICT", row.get("id"), field, expected, row.get(field),
                                "核实该方法结转与直接归属的完整订单身份");
                    }
                }
            }
        }
    }

    /**
     * 旧公共结转以真实出库及该代成功原OBD映射证明已履约，不能按当前专项归属重新补一次成本。
     */
    private boolean provenLegacyPublicPair(JSONObject outbound, List<JSONObject> completed) {
        if (!Objects.equals(outbound.getInteger("actionType"), 9) || completed.size() != 2
                || completed.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2
                || !positive(outbound, "mapId") || !positive(outbound, "migrationBatchId")
                || !"wms_inv_obd_record".equals(outbound.getString("sourceTable"))
                || outbound.getString("operationId") == null || !outbound.getString("operationId").startsWith("MIG-OUTBOUND-")
                || outbound.getString("sourcePrimaryKey") == null
                || !outbound.getString("sourcePrimaryKey").matches("[0-9]+")) {
            return false;
        }
        String factKey = "MIG-COST-" + outbound.getLong("movementDetailId");
        String orderKey = "wms_inv_obd_record:" + outbound.getString("sourcePrimaryKey") + ":" + factKey;
        Long replayBatchId = completed.get(0).getLong("replayBatchId");
        return positive(completed.get(0), "replayBatchId") && completed.stream().allMatch(row -> {
            JSONObject payload = row.getString("payload") == null ? null : JSON.parseObject(row.getString("payload"));
            return payload != null && Boolean.TRUE.equals(payload.getBoolean("migration"))
                    && Objects.equals(row.getInteger("status"), 2)
                    && row.getInteger("costMethod") != null && List.of(0, 1).contains(row.getInteger("costMethod"))
                    && Objects.equals(row.getInteger("settlementType"), 1)
                    && Objects.equals(row.getLong("replayBatchId"), replayBatchId)
                    && Objects.equals(row.getLong("sourceMigrationBatchId"), outbound.getLong("migrationBatchId"))
                    && factKey.equals(row.getString("factKey")) && orderKey.equals(row.getString("settlementOrderKey"))
                    && "0:0:0:0".equals(key(row))
                    && number(row, "quantity").compareTo(number(outbound, "quantity")) == 0
                    && List.of("pdId", "skuPdId", "warehouseType", "movementId", "movementDetailId").stream()
                    .allMatch(field -> outbound.get(field) != null && sameValue(outbound.get(field), row.get(field)));
        });
    }

    private void validateLedgers(JSONObject group, Map<String, BigDecimal> variances, MigrationCostRepairPlan plan) {
        List<JSONObject> layers = rows(group, "layers");
        List<JSONObject> pools = rows(group, "pools");
        Map<String, List<JSONObject>> layersByKey = layers.stream().collect(Collectors.groupingBy(this::key));
        Map<String, Long> poolCounts = pools.stream().collect(Collectors.groupingBy(
                row -> key(row) + ":" + row.getInteger("costMethod"), Collectors.counting()));
        for (JSONObject row : layers) {
            boolean quantityInvalid = number(row, "quantity").signum() < 0;
            boolean amountInvalid = number(row, "amount").signum() < 0
                    || number(row, "quantity").signum() == 0 && number(row, "amount").signum() != 0;
            boolean methodInvalid = !Objects.equals(row.getInteger("costMethod"), 1);
            boolean statusInvalid = row.getInteger("status") == null || !List.of(0, 1).contains(row.getInteger("status"))
                    || number(row, "quantity").signum() > 0 && !Objects.equals(row.getInteger("status"), 0);
            if (quantityInvalid || amountInvalid || methodInvalid || statusInvalid) {
                if (quantityInvalid) {
                    ledgerIssue(plan, "COST_LAYER_QUANTITY_AMOUNT_CONFLICT", row, "quantity", row.get("quantity"), null);
                }
                if (amountInvalid) {
                    ledgerIssue(plan, "COST_LAYER_QUANTITY_AMOUNT_CONFLICT", row, "amount", row.get("amount"), row.get("quantity"));
                }
                if (methodInvalid) {
                    ledgerIssue(plan, "COST_LAYER_QUANTITY_AMOUNT_CONFLICT", row, "costMethod", row.get("costMethod"), null);
                }
                if (statusInvalid) {
                    ledgerIssue(plan, "COST_LAYER_QUANTITY_AMOUNT_CONFLICT", row, "status", row.get("status"), row.get("quantity"));
                }
            }
        }
        for (JSONObject pool : pools) {
            if (pool.getInteger("costMethod") == null || !List.of(0, 1).contains(pool.getInteger("costMethod"))) {
                ledgerIssue(plan, "COST_POOL_DIMENSION_CONFLICT", pool, "costMethod", pool.get("costMethod"), List.of(0, 1));
            }
            if (poolCounts.get(key(pool) + ":" + pool.getInteger("costMethod")) > 1) {
                ledgerIssue(plan, "COST_POOL_DIMENSION_CONFLICT", pool, "costMethod", pool.get("costMethod"), key(pool));
            }
            for (String field : List.of("quantity", "amount")) {
                boolean provenBookAmount = field.equals("amount") && !variances.isEmpty()
                        && (Objects.equals(pool.getInteger("costMethod"), 1)
                        ? sum(layersByKey.getOrDefault(key(pool), List.of()), "amount")
                        .add(variances.getOrDefault(key(pool), BigDecimal.ZERO)).compareTo(number(pool, "amount")) == 0
                        : historicalValuationPlanner.bookBalanceMatches(group, pool));
                if (number(pool, field).signum() < 0 && !provenBookAmount) {
                    ledgerIssue(plan, "COST_POOL_QUANTITY_AMOUNT_CONFLICT", pool, field, pool.get(field), null);
                }
            }
            if (Objects.equals(pool.getInteger("costMethod"), 1)) {
                List<JSONObject> matching = layersByKey.getOrDefault(key(pool), List.of());
                for (String field : List.of("quantity", "amount")) {
                    BigDecimal layerValue = sum(matching, field);
                    // 历史记账与原切片估值各自保存；仅完整证明的差额可进入等式，禁止抹平原成本。
                    BigDecimal variance = field.equals("amount") ? variances.getOrDefault(key(pool), BigDecimal.ZERO) : BigDecimal.ZERO;
                    if (layerValue.add(variance).compareTo(number(pool, field)) != 0) {
                        ledgerIssue(plan, "COST_FIFO_LAYER_POOL_MISMATCH", pool, field, pool.get(field), layerValue);
                    }
                }
            }
        }
    }

    private void ledgerIssue(MigrationCostRepairPlan plan, String code, JSONObject row,
                             String field, Object target, Object source) {
        plan.issue(code, row.get("id"), field, target, source, "核对该层/池原始收发与结转，不以当前差额覆盖有效账本");
    }

    private void buildPlan(Map<String, JSONObject> needs, List<JSONObject> layers, List<JSONObject> pools,
                           MigrationCostRepairPlan plan, Long operatorId, List<Long> billIds) {
        List<JSONObject> publicPools = pools.stream().filter(row -> row.getInteger("costScopeType") == 0).toList();
        BigDecimal reserve = BigDecimal.ZERO;
        BigDecimal allGap = BigDecimal.ZERO;
        for (JSONObject need : needs.values()) {
            if (need.getInteger("costScopeType") == 0) {
                reserve = reserve.add(number(need, "quantity"));
                continue;
            }
            List<JSONObject> special = layers.stream().filter(row -> key(row).equals(key(need)) && sameSource(need, row)).toList();
            BigDecimal gap = number(need, "quantity").subtract(sum(special, "quantity"));
            List<JSONObject> specialPools = pools.stream().filter(row -> key(row).equals(key(need))).toList();
            if (!special.isEmpty() || !specialPools.isEmpty()) {
                if (specialPools.size() != 2) {
                    plan.issue("COST_SPECIAL_DUAL_POOL_MISMATCH", need.get("orderId"), "costMethods", List.of(0, 1),
                            specialPools.stream().map(row -> row.get("costMethod")).toList(), "核实专项订单双方法成本池，不凭单账补差");
                }
                BigDecimal totalSpecial = sum(layers.stream().filter(row -> key(row).equals(key(need))).toList(), "quantity");
                for (JSONObject pool : specialPools) {
                    if (number(pool, "quantity").compareTo(totalSpecial) != 0) {
                        plan.issue("COST_SPECIAL_DUAL_POOL_MISMATCH", pool.get("id"), "quantity", totalSpecial,
                                pool.get("quantity"), "核实该专项池数量与FIFO专项层净量");
                    }
                }
            }
            if (gap.signum() < 0) {
                plan.issue("COST_SPECIAL_EXCESS_REQUIRES_SOURCE_PROOF", need.get("orderId"), "specialQuantity",
                        need.get("quantity"), sum(special, "quantity"), "专项超额必须追溯来源，禁止剥量猜回公共");
            }
            need.put("gap", gap);
            allGap = allGap.add(gap);
        }
        if (!plan.getIssues().isEmpty()) {
            plan.issue("DEPENDENT_CHECK_NOT_RUN", plan.getResult().getTargetId(), "publicSourceSplit", null, null,
                    "专项缺口或双账不一致，尚未根据不完整需求计算公共拆转");
            fail(plan.getIssues().get(0).getString("code"));
        }
        if (allGap.signum() == 0 || needs.values().stream().noneMatch(need -> need.getInteger("costScopeType") == 1
                && number(need, "gap").signum() > 0 && (billIds == null || billIds.isEmpty()
                || billIds.contains(need.getLong("orderId"))))) {
            return;
        }
        if (rowsFromNeedsInvalid(needs)) {
            for (JSONObject need : needs.values()) {
                if (Objects.equals(need.getInteger("costScopeType"), 1)) {
                    for (String field : List.of("orderType", "orderId", "orderLineId")) {
                        if (need.getLong(field) == null || need.getLong(field) <= 0) {
                            plan.issue("COST_SPECIAL_ORDER_IDENTITY_INVALID", need.get("orderId"), field,
                                    need.get(field), null, "补齐该专项需求的完整订单身份");
                        }
                    }
                }
            }
        }
        if (publicPools.size() != 2 || publicPools.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2) {
            plan.issue("COST_PUBLIC_DUAL_POOL_MISSING", plan.getResult().getTargetId(), "costMethods", List.of(0, 1),
                    publicPools.stream().map(row -> row.get("costMethod")).toList(), "公共成本池两个方法必须唯一成对存在");
        }
        if (Stream.concat(pools.stream(), layers.stream()).map(row -> row.getString("currency")).distinct().count() != 1) {
            for (JSONObject row : Stream.concat(pools.stream(), layers.stream()).toList()) {
                plan.issue("COST_CURRENCY_IDENTITY_CONFLICT", row.get("id"), "currency", null, row.get("currency"),
                        "组内币种不唯一，核对各层和池原始币种");
            }
        }
        BigDecimal required = reserve.add(allGap);
        for (JSONObject pool : publicPools) {
            if (number(pool, "quantity").compareTo(required) < 0) {
                plan.issue("COST_PUBLIC_DEMAND_OR_SOURCE_INSUFFICIENT", pool.get("id"), "quantity", required,
                        pool.get("quantity"), "公共保留需求与全部专项缺口之和必须同时受双方法公共量支持");
            }
        }
        List<JSONObject> sources = layers.stream().filter(row -> row.getInteger("costScopeType") == 0
                && row.getString("layerNo") != null && row.getString("layerNo").startsWith("MIG-LAYER-")
                && row.getLong("movementDetailId") != null && row.getLong("movementDetailId") > 0).toList();
        if (sum(sources, "quantity").compareTo(allGap) < 0) {
            plan.issue("COST_MIGRATION_LAYER_SOURCE_INSUFFICIENT", plan.getResult().getTargetId(), "migrationLayerQuantity",
                    allGap, sum(sources, "quantity"), "可追溯MIG-LAYER原来源不足，禁止挪用其他来源成本层");
        }
        validateSourceGaps(needs, sources, plan);
        if (!plan.getIssues().isEmpty()) {
            fail(plan.getIssues().get(0).getString("code"));
        }
        for (JSONObject need : needs.values()) {
            if (need.getInteger("costScopeType") == 1 && number(need, "gap").signum() > 0
                    && (billIds == null || billIds.isEmpty() || billIds.contains(need.getLong("orderId")))) {
                split(need, sources.stream().filter(source -> sameSource(need, source)).toList(), pools, plan, operatorId);
            }
        }
    }

    private boolean rowsFromNeedsInvalid(Map<String, JSONObject> needs) {
        return needs.values().stream().anyMatch(row -> row.getInteger("costScopeType") == 1
                && (row.getInteger("orderType") == null || row.getInteger("orderType") <= 0
                || row.getLong("orderId") == null || row.getLong("orderId") <= 0
                || row.getLong("orderLineId") == null || row.getLong("orderLineId") <= 0));
    }

    private void split(JSONObject need, List<JSONObject> sources, List<JSONObject> pools,
                       MigrationCostRepairPlan plan, Long operatorId) {
        BigDecimal remaining = number(need, "gap");
        BigDecimal fifoAmount = BigDecimal.ZERO;
        for (JSONObject source : sources) {
            if (remaining.signum() == 0) {
                break;
            }
            BigDecimal quantity = remaining.min(number(source, "quantity"));
            if (quantity.signum() <= 0) {
                continue;
            }
            BigDecimal amount = prorate(number(source, "amount"), quantity, number(source, "quantity"));
            JSONObject update = update(source, quantity.negate(), amount.negate(), operatorId);
            merge(plan.getLayerUpdates(), update);
            // 后续专项层需与公共源层关联，批量插入前预生成新层主键。
            JSONObject inserted = insert(source, need, quantity, amount, operatorId);
            plan.getLayerInserts().add(inserted);
            source.put("quantity", update.get("newQuantity"));
            source.put("amount", update.get("newAmount"));
            remaining = remaining.subtract(quantity);
            fifoAmount = fifoAmount.add(amount);
        }
        if (remaining.signum() != 0) {
            fail("COST_MIGRATION_LAYER_SOURCE_INSUFFICIENT");
        }
        for (int method = 0; method <= 1; method++) {
            int selected = method;
            JSONObject source = pools.stream().filter(row -> row.getInteger("costScopeType") == 0
                    && row.getInteger("costMethod") == selected).findFirst().orElseThrow();
            BigDecimal quantity = number(need, "gap");
            BigDecimal amount = method == 1 ? fifoAmount
                    : prorate(number(source, "amount"), quantity, number(source, "quantity"));
            // 原负余额即使可解释，也不能拆成负金额的新专项池。
            if (amount.signum() < 0 || amount.compareTo(number(source, "amount")) > 0) {
                fail("COST_SOURCE_AMOUNT_INSUFFICIENT");
            }
            JSONObject sourceUpdate = update(source, quantity.negate(), amount.negate(), operatorId);
            merge(plan.getPoolUpdates(), sourceUpdate);
            source.put("quantity", sourceUpdate.get("newQuantity"));
            source.put("amount", sourceUpdate.get("newAmount"));
            JSONObject target = pools.stream().filter(row -> key(row).equals(key(need))
                    && row.getInteger("costMethod") == selected).findFirst().orElse(null);
            if (target == null) {
                Map<String, Object> prior = plan.getPoolInserts().stream().filter(row ->
                        Objects.equals(row.get("sourceId"), source.getLong("id"))
                                && Objects.equals(row.get("orderId"), need.getLong("orderId"))
                                && Objects.equals(row.get("orderType"), need.getInteger("orderType"))
                                && Objects.equals(row.get("orderLineId"), need.getLong("orderLineId"))).findFirst().orElse(null);
                if (prior == null) {
                    plan.getPoolInserts().add(insert(source, need, quantity, amount, operatorId));
                } else {
                    prior.put("quantity", new BigDecimal(prior.get("quantity").toString()).add(quantity));
                    prior.put("amount", new BigDecimal(prior.get("amount").toString()).add(amount));
                }
            } else {
                JSONObject updated = update(target, quantity, amount, operatorId);
                merge(plan.getPoolUpdates(), updated);
                target.put("quantity", updated.get("newQuantity"));
                target.put("amount", updated.get("newAmount"));
            }
        }
    }

    private JSONObject insert(JSONObject source, JSONObject need, BigDecimal quantity,
                              BigDecimal amount, Long operatorId) {
        JSONObject row = new JSONObject();
        row.put("sourceId", source.getLong("id"));
        row.put("sourceVersion", source.getLong("version"));
        // 新池和新层在写入前已进入同组审计计划，必须预先确定主键。
        row.put("newId", IdWorker.getId());
        row.put("sourceKey", Boolean.TRUE.equals(need.getBoolean("historicalPublicCostPoolProven"))
                ? scopedSourceKey(source.getLong("id"), row.getLong("newId"), need) : "RPR-" + row.getLong("newId"));
        row.put("orderType", need.getInteger("orderType"));
        row.put("orderId", need.getLong("orderId"));
        row.put("orderLineId", need.getLong("orderLineId"));
        row.put("quantity", quantity);
        row.put("amount", amount);
        row.put("operatorId", operatorId);
        return row;
    }

    private JSONObject update(JSONObject source, BigDecimal quantity, BigDecimal amount, Long operatorId) {
        JSONObject row = new JSONObject();
        row.put("id", source.getLong("id"));
        row.put("oldVersion", source.getLong("version"));
        row.put("oldQuantity", source.getBigDecimal("quantity"));
        row.put("oldAmount", source.getBigDecimal("amount"));
        row.put("newQuantity", source.getBigDecimal("quantity").add(quantity));
        row.put("newAmount", source.getBigDecimal("amount").add(amount));
        row.put("operatorId", operatorId);
        return row;
    }

    private void merge(List<Map<String, Object>> updates, JSONObject row) {
        Map<String, Object> previous = updates.stream().filter(old -> Objects.equals(old.get("id"), row.get("id")))
                .findFirst().orElse(null);
        if (previous == null) {
            updates.add(row);
        } else {
            previous.put("newQuantity", row.get("newQuantity"));
            previous.put("newAmount", row.get("newAmount"));
        }
    }

    private JSONObject newNeed(JSONObject ownership) {
        JSONObject need = new JSONObject();
        need.put("costScopeType", ownership.getInteger("costScopeType"));
        need.put("orderType", ownership.getInteger("orderType"));
        need.put("orderId", ownership.getLong("orderId"));
        need.put("orderLineId", ownership.getLong("orderLineId"));
        need.put("quantity", BigDecimal.ZERO);
        need.put("receiptMovementDetailId", ownership.get("receiptMovementDetailId"));
        need.put("legacyIbdId", ownership.get("legacyIbdId"));
        return need;
    }

    /**
     * 原IBD标记确定成本身份；当前冻结、绑定或归属残留订单不能把公共来源变为专项。
     */
    private JSONObject normalizedOwnership(JSONObject group, JSONObject raw, MigrationCostRepairPlan plan) {
        Map<Long, List<JSONObject>> indexed = originIndex(group);
        JSONObject normalized = new JSONObject(raw);
        List<JSONObject> origins = raw.getLong("receiptMovementDetailId") == null ? List.of()
                : indexed.getOrDefault(raw.getLong("receiptMovementDetailId"), List.of());
        if (origins.size() == 1 && !Objects.equals(origins.get(0).getInteger("originStatus"), 0)) {
            JSONObject online = onlineOrigin(group, origins.get(0), raw.getLong("ownershipId"));
            if (online != null) {
                origins = List.of(online);
            }
        }
        if (origins.size() != 1 || !Objects.equals(origins.get(0).getInteger("originStatus"), 0)) {
            plan.issue("COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", raw.get("ownershipId"), "receiptMovementDetailId",
                    raw.get("receiptMovementDetailId"), origins, "核对唯一原实收与旧IBD专项标记，不按当前订单占用推定专项");
            return normalized;
        }
        JSONObject origin = origins.get(0);
        for (String field : List.of("pdId", "skuPdId", "warehouseType")) {
            if (!Objects.equals(String.valueOf(raw.get(field)), String.valueOf(origin.get(field)))) {
                plan.issue("COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", raw.get("ownershipId"), field,
                        raw.get(field), origin.get(field), "归属与原实收必须在完整产品和仓别身份内一致");
            }
        }
        Integer scope = origin.getInteger("costScopeType");
        boolean valid = Objects.equals(scope, 0) || Objects.equals(scope, 1)
                && origin.getInteger("orderType") != null && List.of(12, 13, 40, 62).contains(origin.getInteger("orderType"))
                && origin.getLong("orderId") != null && origin.getLong("orderId") > 0
                && origin.getLong("orderLineId") != null && origin.getLong("orderLineId") > 0;
        if (!valid) {
            plan.issue("COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", raw.get("ownershipId"), "originOrder",
                    raw, origin, "原IBD仅能唯一解析公共或真实销售/售后订单行");
        }
        normalized.put("costScopeType", scope);
        normalized.put("legacyIbdId", origin.get("legacyIbdId"));
        for (String field : List.of("orderType", "orderId", "orderLineId")) {
            normalized.put(field, Objects.equals(scope, 0) ? 0 : origin.get(field));
        }
        return normalized;
    }

    private String sourceKey(JSONObject ownership) {
        return ownership.get("receiptMovementDetailId") + ":" + key(ownership);
    }

    private void validateOriginLayers(JSONObject group, List<JSONObject> layers, MigrationCostRepairPlan plan,
                                      boolean historicalPublicPool) {
        Map<Long, List<JSONObject>> origins = originIndex(group);
        Map<String, JSONObject> sourceLayers = layers.stream().collect(Collectors.toMap(row -> row.getLong("id").toString(), row -> row));
        for (JSONObject layer : layers) {
            if (!Objects.equals(layer.getInteger("costScopeType"), 1)) {
                continue;
            }
            List<JSONObject> matching = layer.getLong("movementDetailId") == null ? List.of()
                    : origins.getOrDefault(layer.getLong("movementDetailId"), List.of());
            if (matching.size() == 1 && !Objects.equals(matching.get(0).getInteger("originStatus"), 0)) {
                JSONObject context = matching.get(0);
                List<JSONObject> online = rows(group, "ownerships").stream()
                        .filter(own -> Objects.equals(own.getLong("receiptMovementDetailId"), layer.getLong("movementDetailId")))
                        .map(own -> onlineOrigin(group, context, own.getLong("ownershipId")))
                        .filter(Objects::nonNull).filter(origin -> Objects.equals(origin.getLong("onlineLayerId"), layer.getLong("id")))
                        .toList();
                matching = online;
            }
            if (matching.size() != 1 || !Objects.equals(matching.get(0).getInteger("originStatus"), 0)) {
                plan.issue("COST_ORIGINAL_INBOUND_IDENTITY_UNPROVEN", layer.get("id"), "movementDetailId",
                        layer.get("movementDetailId"), matching, "已有专项层也必须有唯一已核原IBD来源，不能因缺归属需求而跳过");
            } else if (!key(layer).equals(key(matching.get(0)))
                    && !(historicalPublicPool && provenScopeTransfer(sourceLayers, layer))) {
                plan.issue("COST_ORIGINAL_INBOUND_LAYER_SCOPE_CONFLICT", layer.get("id"), "costScope/order",
                        layer, matching.get(0), "原来源公共或属于其他原订单；禁止以已有专项层反证原身份或继续补差");
            }
        }
    }

    /**
     * 跨实收成本拆转须保留真实公共源层、目标维度及新层身份；前置完整封存/守恒证明不可省略。
     */
    private boolean provenScopeTransfer(Map<String, JSONObject> sourceLayers, JSONObject layer) {
        String sourceKey = layer.getString("sourceKey");
        String[] parts = sourceKey == null ? new String[0] : sourceKey.split(":");
        JSONObject source = parts.length == 7 ? sourceLayers.get(parts[1]) : null;
        return source != null && "0:0:0:0".equals(key(source))
                && source.getString("layerNo") != null && source.getString("layerNo").startsWith("MIG-LAYER-")
                && sameValue(source.get("movementId"), layer.get("movementId"))
                && sameValue(source.get("movementDetailId"), layer.get("movementDetailId"))
                && sourceKey.equals(scopedSourceKey(source.getLong("id"), layer.getLong("id"), layer));
    }

    private String scopedSourceKey(Long sourceId, Long newId, JSONObject target) {
        return "RPR-SCOPE:" + sourceId + ":" + newId + ":" + key(target);
    }

    /**
     * 在线实收以原操作、唯一完成入库双账及精确源层证明身份；没有旧IBD是正常分支，现owner不作来源。
     */
    private JSONObject onlineOrigin(JSONObject group, JSONObject context, Long ownershipId) {
        String operation = context.getString("receiptOperationId");
        if (operation == null || !operation.startsWith("ERP-ENTRY-CONFIRM-")
                || !Objects.equals(context.getInteger("receiptActionType"), 3)
                || positive(context, "legacyIbdId") || positive(context, "mapId")
                || !positive(context, "receiptMovementId") || !positive(context, "receiptMovementDetailId")
                || number(context, "quantity").signum() <= 0 || ownershipId == null || ownershipId <= 0) {
            return null;
        }
        String factKey = "RECEIPT:" + context.getLong("receiptMovementDetailId") + ":" + ownershipId;
        String sourceKey = operation + ":" + factKey;
        List<JSONObject> pair = rows(group, "settlements").stream().filter(row -> Objects.equals(
                row.getLong("movementDetailId"), context.getLong("receiptMovementDetailId"))).toList();
        List<JSONObject> sources = rows(group, "layers").stream()
                .filter(row -> sourceKey.equals(row.getString("sourceKey"))).toList();
        if (pair.size() != 2 || pair.stream().map(row -> row.getInteger("costMethod")).distinct().count() != 2
                || sources.size() != 1) {
            return null;
        }
        JSONObject fifo = pair.stream().filter(row -> Objects.equals(row.getInteger("costMethod"), 1)).findFirst().orElse(null);
        JSONObject layer = sources.get(0);
        if (fifo == null || !sameValue(context.get("receiptMovementId"), layer.get("movementId"))
                || !sameValue(context.get("receiptMovementDetailId"), layer.get("movementDetailId"))
                || !Objects.equals(layer.getInteger("costMethod"), 1) || !key(layer).equals(key(fifo))
                || number(layer, "originalQuantity").compareTo(number(context, "quantity")) != 0
                || number(layer, "originalAmount").compareTo(number(fifo, "amount")) != 0) {
            return null;
        }
        for (JSONObject row : pair) {
            JSONObject payload = row.getString("payload") == null ? null : JSON.parseObject(row.getString("payload"));
            if (payload == null || Boolean.TRUE.equals(payload.getBoolean("migration"))
                    || !Objects.equals(row.getInteger("status"), 2) || !Objects.equals(row.getInteger("settlementType"), 0)
                    || row.getInteger("costMethod") == null || !List.of(0, 1).contains(row.getInteger("costMethod"))
                    || !("INBOUND:" + factKey).equals(row.getString("factKey"))
                    || !sourceKey.equals(row.getString("settlementOrderKey"))
                    || !sameValue(context.get("receiptMovementId"), payload.get("movementId"))
                    || !sameValue(context.get("receiptMovementDetailId"), payload.get("movementDetailId"))
                    || !sameValue(context.get("receiptMovementId"), row.get("movementId"))
                    || number(row, "quantity").compareTo(number(context, "quantity")) != 0 || !key(row).equals(key(fifo))) {
                return null;
            }
            for (String field : List.of("pdId", "skuPdId", "warehouseType")) {
                if (!sameValue(context.get(field), row.get(field)) || !sameValue(context.get(field), layer.get(field))) {
                    return null;
                }
            }
        }
        JSONObject origin = new JSONObject(context);
        origin.put("costScopeType", fifo.getInteger("costScopeType"));
        for (String field : List.of("orderType", "orderId", "orderLineId")) {
            origin.put(field, fifo.get(field));
        }
        // 原实收关联订单也须与当时入库双账一致，不能拿当前归属来反证成本来源。
        for (String field : List.of("Type", "Id", "LineId")) {
            if (!sameValue(context.get("receiptRelatedOrder" + field), fifo.get("order" + field))) {
                return null;
            }
        }
        if (origin.getInteger("costScopeType") == null || !List.of(0, 1).contains(origin.getInteger("costScopeType"))
                || Objects.equals(origin.getInteger("costScopeType"), 0) && !"0:0:0:0".equals(key(origin))) {
            return null;
        }
        origin.put("legacyIbdId", 0);
        origin.put("originStatus", 0);
        origin.put("originCode", "COST_ONLINE_RECEIPT_PROVEN");
        origin.put("onlineLayerId", layer.getLong("id"));
        return origin;
    }

    private boolean positive(JSONObject row, String field) {
        Long value = row.getLong(field);
        return value != null && value > 0;
    }

    private boolean sameValue(Object left, Object right) {
        return left != null && right != null && Objects.equals(left.toString(), right.toString());
    }

    private Map<Long, List<JSONObject>> originIndex(JSONObject group) {
        return group.getJSONArray("origins") == null ? Map.of() : rows(group, "origins").stream()
                .filter(row -> row.getLong("receiptMovementDetailId") != null)
                .collect(Collectors.groupingBy(row -> row.getLong("receiptMovementDetailId")));
    }

    private boolean sameSource(JSONObject need, JSONObject layer) {
        return Boolean.TRUE.equals(need.getBoolean("historicalPublicCostPoolProven"))
                || need.getLong("receiptMovementDetailId") != null
                && Objects.equals(need.getLong("receiptMovementDetailId"), layer.getLong("movementDetailId"))
                && (layer.getLong("legacyIbdId") == null || layer.getLong("legacyIbdId") == 0
                || Objects.equals(need.getLong("legacyIbdId"), layer.getLong("legacyIbdId")));
    }

    private void validateSourceGaps(Map<String, JSONObject> needs, List<JSONObject> sources, MigrationCostRepairPlan plan) {
        for (JSONObject need : needs.values()) {
            if (!Objects.equals(need.getInteger("costScopeType"), 1) || number(need, "gap").signum() <= 0) {
                continue;
            }
            BigDecimal actual = sum(sources.stream().filter(source -> sameSource(need, source)).toList(), "quantity");
            if (actual.compareTo(number(need, "gap")) < 0) {
                plan.issue("COST_ORIGINAL_INBOUND_LAYER_INSUFFICIENT", need.get("receiptMovementDetailId"), "quantity",
                        need.get("gap"), actual, "仅允许原IBD对应的同原订单来源补专项，禁止借其他公共来源");
            }
        }
    }

    private String key(JSONObject row) {
        Integer scope = row.getInteger("costScopeType");
        if (scope == null) {
            scope = row.getInteger("ownershipType");
        }
        return scope + ":" + row.getInteger("orderType") + ":" + row.getLong("orderId") + ":" + row.getLong("orderLineId");
    }

    private BigDecimal prorate(BigDecimal amount, BigDecimal quantity, BigDecimal total) {
        if (total.signum() <= 0 || quantity.compareTo(total) > 0) {
            fail("COST_SOURCE_QUANTITY_INVALID");
        }
        return quantity.compareTo(total) == 0 ? amount : amount.multiply(quantity).divide(total, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal number(JSONObject row, String name) {
        return Objects.requireNonNullElse(row.getBigDecimal(name), BigDecimal.ZERO);
    }

    private BigDecimal sum(List<JSONObject> rows, String name) {
        return rows.stream().map(row -> number(row, name)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<JSONObject> rows(JSONObject group, String name) {
        return group.getJSONArray(name).toJavaList(JSONObject.class);
    }

    private void fail(String code) {
        throw new IllegalArgumentException(code);
    }
}
