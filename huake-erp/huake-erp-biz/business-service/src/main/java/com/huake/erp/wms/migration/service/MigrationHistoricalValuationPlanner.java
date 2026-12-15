package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.JHLongUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 从封存双账及逐层消费证明历史记账和FIFO估值差额，不改写成本量额。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationHistoricalValuationPlanner {
    private final MigrationHistoricalConsumptionProofPlanner consumptionProofPlanner;

    /**
     * 仅接受同一迁移代的完整原账组；在线后继或无法证明的来源仍走原严格校验。
     *
     * @param group 同SKU仓别完整双账、层、池及原封存结果
     * @return 已证明的各FIFO成本维度差额；证据不足返回空集合，不授权放宽校验
     */
    public Map<String, BigDecimal> variances(JSONObject group) {
        if (group.getJSONArray("frozenResults") == null) {
            return Map.of();
        }
        // 1. 每一条当前账均须与唯一原结果绑定，不能仅根据差额相等认可历史口径。
        List<JSONObject> settlements = rows(group, "settlements");
        boolean scopeCorrected = settlements.stream().anyMatch(this::scopeCorrected);
        if (settlements.isEmpty() || !frozenGroup(group, settlements)
                || scopeCorrected && (settlements.stream().anyMatch(row -> !scopeCorrected(row))
                || settlements.stream().map(row -> correction(row).getString("inputDigest")).distinct().count() != 1)) {
            return Map.of();
        }
        Map<Long, JSONObject> sources = new LinkedHashMap<>();
        for (JSONObject row : settlements) {
            if (Objects.equals(row.getInteger("costMethod"), 1) && Objects.equals(row.getInteger("settlementType"), 0)) {
                if (positive(row, "originalSettlementId") || sources.put(row.getLong("id"), row) != null) {
                    return Map.of();
                }
            }
        }
        Map<Long, JSONObject> remaining = new LinkedHashMap<>();
        sources.forEach((id, row) -> remaining.put(id, JSONObject.of("quantity", row.get("quantity"), "amount", row.get("amount"))));
        if (rows(group, "layers").stream().map(row -> row.getLong("id")).distinct().count() != rows(group, "layers").size()) {
            return Map.of();
        }
        Map<Long, JSONObject> layers = rows(group, "layers").stream()
                .collect(Collectors.toMap(row -> row.getLong("id"), row -> row));
        Map<String, BigDecimal> variances = new LinkedHashMap<>();
        for (JSONObject row : settlements) {
            if (!Objects.equals(row.getInteger("costMethod"), 1)) {
                continue;
            }
            variances.putIfAbsent(key(row), BigDecimal.ZERO);
            if (!Objects.equals(row.getInteger("settlementType"), 0)
                    && !consume(row, sources, remaining, variances, layers)) {
                return Map.of();
            }
        }
        // 2. 用原入库减原切片独立重算全部真实层，拆转前后同一实收总量额必须守恒。
        if (!layersMatch(group, sources, remaining) || !poolTotalsMatch(group, settlements)
                || scopeCorrected && !correctedPoolsMatch(group, settlements)) {
            return Map.of();
        }
        log.debug("历史双金额口径已证明 target={} settlements={} sources={}",
                group.get("targetId"), settlements.size(), sources.size());
        return variances;
    }

    /**
     * 保留重复证据并逐账校验完整原载荷；新添消费证明不改变原冻结事实。
     */
    private boolean frozenGroup(JSONObject group, List<JSONObject> settlements) {
        Map<Long, List<JSONObject>> frozen = rows(group, "frozenResults").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("settlementId")));
        Map<String, List<JSONObject>> pairs = settlements.stream().collect(Collectors.groupingBy(row -> row.getString("factKey")));
        Long batch = settlements.get(0).getLong("replayBatchId");
        Long sourceBatch = settlements.get(0).getLong("sourceMigrationBatchId");
        if (!positive(settlements.get(0), "replayBatchId") || !positive(settlements.get(0), "sourceMigrationBatchId")
                || settlements.stream().map(row -> row.getLong("id")).distinct().count() != settlements.size()) {
            return false;
        }
        for (JSONObject row : settlements) {
            JSONObject payload = JSON.parseObject(row.getString("payload"));
            List<JSONObject> pair = pairs.get(row.getString("factKey"));
            if (payload == null || !Boolean.TRUE.equals(payload.getBoolean("migration"))
                    || !Objects.equals(row.getInteger("status"), 2)
                    || row.getInteger("settlementType") == null || !List.of(0, 1, 4).contains(row.getInteger("settlementType"))
                    || !Objects.equals(row.getLong("replayBatchId"), batch)
                    || !Objects.equals(row.getLong("sourceMigrationBatchId"), sourceBatch)
                    || !positive(row, "movementId") || !positive(row, "movementDetailId")
                    || pair.size() != 2 || pair.stream().map(value -> value.getInteger("costMethod")).distinct().count() != 2
                    || row.getInteger("costMethod") == null || !List.of(0, 1).contains(row.getInteger("costMethod"))
                    || !positiveAmount(row, "quantity", false) || !positiveAmount(row, "amount", true)
                    || !sameIdentity(group, row)) {
                return false;
            }
            for (String field : List.of("quantity", "movementId", "movementDetailId", "settlementType",
                    "costScopeType", "orderType", "orderId", "orderLineId")) {
                if (!sameNumber(row.get(field), pair.get(0).get(field))) {
                    return false;
                }
            }
            JSONObject target = new JSONObject(row);
            target.put("tenantId", group.get("tenantId"));
            target.put("orgId", group.get("orgId"));
            JSONObject snapshot = JSONObject.of("target", target, "frozenResults", frozen.getOrDefault(row.getLong("id"), List.of()));
            if (consumptionProofPlanner.frozenResult(snapshot) == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 记账额与消费额分别累计，负金额或缺原来源不能作为差额证明。
     */
    private boolean consume(JSONObject row, Map<Long, JSONObject> sources, Map<Long, JSONObject> remaining,
                            Map<String, BigDecimal> variances, Map<Long, JSONObject> layers) {
        JSONObject payload = JSON.parseObject(row.getString("payload"));
        JSONObject correction = correction(row);
        boolean corrected = scopeCorrected(row);
        JSONObject evidence = corrected ? correction : payload;
        String fieldName = corrected ? "consumptions" : "fifoLayers";
        if (evidence.getJSONArray(fieldName) == null || evidence.getJSONArray(fieldName).isEmpty()) {
            return false;
        }
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        for (JSONObject slice : rows(evidence, fieldName)) {
            JSONObject source = sources.get(slice.getLong("layerSettlementId"));
            if (source == null || !sameIdentity(row, source) || !key(row).equals(key(source))
                    || !positiveAmount(slice, "quantity", false) || !positiveAmount(slice, "amount", true)
                    || corrected && !correctedLayerSource(slice, source, layers)) {
                return false;
            }
            JSONObject balance = remaining.get(source.getLong("id"));
            for (String field : List.of("quantity", "amount")) {
                balance.put(field, balance.getBigDecimal(field).subtract(slice.getBigDecimal(field)));
                if (balance.getBigDecimal(field).signum() < 0) {
                    return false;
                }
            }
            quantity = quantity.add(slice.getBigDecimal("quantity"));
            amount = amount.add(slice.getBigDecimal("amount"));
        }
        if (!sameNumber(quantity, row.get("quantity")) || corrected
                && (correction.containsKey("layerConsumedAmount") || correction.containsKey("layerConsumptionDifference"))
                && (!sameNumber(correction.get("layerConsumedAmount"), amount)
                || !sameNumber(correction.get("layerConsumptionDifference"), amount.subtract(row.getBigDecimal("amount"))))) {
            return false;
        }
        variances.merge(key(row), amount.subtract(row.getBigDecimal("amount")), BigDecimal::add);
        return true;
    }

    /**
     * 订正消费绑定真实原层与原入库结转；层池差来自逐片消费，不能用终态差反推。
     */
    private boolean correctedLayerSource(JSONObject slice, JSONObject source, Map<Long, JSONObject> layers) {
        JSONObject layer = layers.get(slice.getLong("layerId"));
        return layer != null && sameIdentity(layer, source) && key(layer).equals(key(source))
                && Objects.equals(layer.getString("sourceKey"), source.getString("factKey"))
                && sameNumber(layer.get("movementId"), source.get("movementId"))
                && sameNumber(layer.get("movementDetailId"), source.get("movementDetailId"));
    }

    private JSONObject correction(JSONObject row) {
        JSONObject payload = JSON.parseObject(row.getString("payload"));
        return payload == null ? null : payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
    }

    private boolean scopeCorrected(JSONObject row) {
        JSONObject correction = correction(row);
        return correction != null && Objects.equals(correction.getInteger("schemaVersion"), 2);
    }

    /**
     * 已订正账按方法和完整范围逐池核实，不能以跨订单金额相互抵消证明双池终态。
     */
    private boolean correctedPoolsMatch(JSONObject group, List<JSONObject> settlements) {
        Map<String, List<JSONObject>> pools = rows(group, "pools").stream()
                .collect(Collectors.groupingBy(row -> row.getInteger("costMethod") + ":" + key(row)));
        if (pools.values().stream().anyMatch(values -> values.size() != 1)
                || settlements.stream().anyMatch(row -> !pools.containsKey(row.getInteger("costMethod") + ":" + key(row)))) {
            return false;
        }
        for (List<JSONObject> values : pools.values()) {
            JSONObject pool = values.get(0);
            boolean hasLedger = settlements.stream().anyMatch(row -> key(row).equals(key(pool))
                    && Objects.equals(row.getInteger("costMethod"), pool.getInteger("costMethod")));
            if (hasLedger ? !bookBalanceMatches(group, pool)
                    : !sameNumber(pool.get("quantity"), 0) || !sameNumber(pool.get("amount"), 0)) {
                return false;
            }
        }
        return true;
    }

    private boolean layersMatch(JSONObject group, Map<Long, JSONObject> sources, Map<Long, JSONObject> remaining) {
        List<JSONObject> layers = rows(group, "layers");
        Map<Long, List<JSONObject>> byMovement = layers.stream().collect(Collectors.groupingBy(row -> row.getLong("movementDetailId")));
        Map<Long, List<JSONObject>> origins = rows(group, "origins").stream()
                .collect(Collectors.groupingBy(row -> row.getLong("receiptMovementDetailId")));
        if (layers.stream().anyMatch(row -> !sameIdentity(group, row) || !Objects.equals(row.getInteger("costMethod"), 1))
                || sources.values().stream().map(row -> row.getLong("movementDetailId")).distinct().count() != sources.size()
                || byMovement.size() != sources.size()) {
            return false;
        }
        for (JSONObject source : sources.values()) {
            List<JSONObject> origin = origins.getOrDefault(source.getLong("movementDetailId"), List.of());
            if (origin.size() != 1 || !Objects.equals(origin.get(0).getInteger("originStatus"), 0)
                    || !sameIdentity(source, origin.get(0)) || !sameNumber(group.get("tenantId"), origin.get(0).get("tenantId"))
                    || !sameNumber(group.get("orgId"), origin.get(0).get("orgId"))
                    || !sameNumber(source.get("movementId"), origin.get(0).get("receiptMovementId"))
                    || !sameNumber(source.get("sourceMigrationBatchId"), origin.get(0).get("migrationBatchId"))) {
                return false;
            }
            List<JSONObject> matching = byMovement.getOrDefault(source.getLong("movementDetailId"), List.of());
            List<JSONObject> original = matching.stream().filter(row -> Objects.equals(row.getString("sourceKey"), source.getString("factKey"))
                    && Objects.equals(row.getString("layerNo"), "MIG-LAYER-" + source.getString("factKey"))).toList();
            if (original.size() != 1 || !sameNumber(original.get(0).get("originalQuantity"), source.get("quantity"))
                    || !sameNumber(original.get(0).get("originalAmount"), source.get("amount"))
                    || !key(original.get(0)).equals(key(source))
                    || matching.stream().anyMatch(row -> !sameNumber(row.get("movementId"), source.get("movementId")))) {
                return false;
            }
            JSONObject balance = remaining.get(source.getLong("id"));
            for (String field : List.of("quantity", "amount")) {
                BigDecimal actual = matching.stream().map(row -> row.getBigDecimal(field)).reduce(BigDecimal.ZERO, BigDecimal::add);
                if (!sameNumber(actual, balance.get(field))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * MWAM没有逐层金额等式，负值只能与该方法同维度原记账净余额精确相符。
     *
     * @param group 完整原账组
     * @param pool 当前成本池
     * @return 原记账量额是否均一致
     */
    public boolean bookBalanceMatches(JSONObject group, JSONObject pool) {
        List<JSONObject> matching = rows(group, "settlements").stream().filter(row -> key(row).equals(key(pool))
                && Objects.equals(row.getInteger("costMethod"), pool.getInteger("costMethod"))).toList();
        return !matching.isEmpty() && List.of("quantity", "amount").stream().allMatch(field -> sameNumber(pool.get(field),
                matching.stream().map(row -> row.getBigDecimal(field).multiply(Objects.equals(row.getInteger("settlementType"), 0)
                        ? BigDecimal.ONE : BigDecimal.ONE.negate())).reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private boolean poolTotalsMatch(JSONObject group, List<JSONObject> settlements) {
        for (int method = 0; method <= 1; method++) {
            int selected = method;
            List<JSONObject> pools = rows(group, "pools").stream().filter(row -> Objects.equals(row.getInteger("costMethod"), selected)).toList();
            if (pools.isEmpty() || pools.stream().anyMatch(row -> !sameIdentity(group, row))) {
                return false;
            }
            for (String field : List.of("quantity", "amount")) {
                BigDecimal expected = settlements.stream().filter(row -> Objects.equals(row.getInteger("costMethod"), selected))
                        .map(row -> row.getBigDecimal(field).multiply(Objects.equals(row.getInteger("settlementType"), 0)
                                ? BigDecimal.ONE : BigDecimal.ONE.negate())).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal actual = pools.stream().map(row -> row.getBigDecimal(field)).reduce(BigDecimal.ZERO, BigDecimal::add);
                if (!sameNumber(actual, expected)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean sameIdentity(JSONObject left, JSONObject right) {
        return List.of("pdId", "skuPdId", "warehouseType").stream().allMatch(field -> sameNumber(left.get(field), right.get(field)));
    }

    private boolean sameNumber(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }

    private boolean positive(JSONObject row, String field) {
        Long value = row.getLong(field);
        return JHLongUtil.isNotNullOrZero(value) && value > 0;
    }

    private boolean positiveAmount(JSONObject row, String field, boolean zeroAllowed) {
        BigDecimal value = row.getBigDecimal(field);
        return value != null && (zeroAllowed ? value.signum() >= 0 : value.signum() > 0);
    }

    private String key(JSONObject row) {
        return row.getInteger("costScopeType") + ":" + row.getInteger("orderType") + ":" + row.getLong("orderId")
                + ":" + row.getLong("orderLineId");
    }

    private List<JSONObject> rows(JSONObject group, String field) {
        return group.getJSONArray(field).toJavaList(JSONObject.class);
    }
}
