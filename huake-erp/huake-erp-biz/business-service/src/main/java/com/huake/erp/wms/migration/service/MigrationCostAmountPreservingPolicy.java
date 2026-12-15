package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 金额保护下的专用范围写入准入；逐行绑定前像，不能用组内净额相等替代原金额不变。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
public final class MigrationCostAmountPreservingPolicy {
    private MigrationCostAmountPreservingPolicy() {
    }

    /**
     * 仅接受已完整证明的算法阶段计划，所有既有金额和单价由专用SQL保持原值。
     *
     * @param plan 完整组计划及原始前像
     * @return 是否可以改用不含金额赋值的专用CAS
     */
    public static boolean permits(MigrationCostRepairPlan plan) {
        if (!Objects.equals(plan.getResult().getStatus(), 6) || !Objects.equals(plan.getResult().getStep(), 2)
                || !plan.getLayerInserts().isEmpty() || !plan.getEvidenceUpdates().isEmpty()
                || !plan.getTransitIdentityUpdates().isEmpty()
                || !plan.getLayerSourceUpdates().isEmpty() || plan.getResult().getBeforePayload() == null
                || !MigrationCostProvenAmountPolicy.completeWrites(plan)) {
            return false;
        }
        JSONObject before = JSON.parseObject(plan.getResult().getBeforePayload());
        Map<Long, JSONObject> settlements = MigrationCostProvenAmountPolicy.uniqueSources(before, "settlements");
        Map<Long, JSONObject> layers = MigrationCostProvenAmountPolicy.uniqueSources(before, "layers");
        Map<Long, JSONObject> pools = MigrationCostProvenAmountPolicy.uniqueSources(before, "pools");
        return plan.getSettlementUpdates().stream().map(JSONObject::new).allMatch(row -> settlement(settlements, row))
                && plan.getLayerUpdates().stream().map(JSONObject::new).allMatch(row -> layer(layers, row))
                && plan.getPoolUpdates().stream().map(JSONObject::new).allMatch(row -> pool(pools, row))
                && plan.getPoolInserts().stream().map(JSONObject::new).allMatch(row -> emptyPool(before, pools, row));
    }

    private static boolean settlement(Map<Long, JSONObject> sources, JSONObject row) {
        JSONObject source = sources.get(row.getLong("id"));
        if (source == null || !originalValues(source, row, List.of("quantity", "originalBusinessAmount", "costVarianceAmount"))
                || !same(source.get("amount"), row.get("oldAmount")) || !same(row.get("oldAmount"), row.get("newAmount"))
                || !same(source.get("costVarianceAmount"), row.get("newVariance"))
                || !same(source.get("version"), row.get("oldVersion"))
                || !Objects.equals(source.getString("payload"), row.getString("oldPayload"))
                || row.getString("newPayload") == null) {
            return false;
        }
        // 原业务载荷逐字段保留；只追加已有规划器证明的范围和消费证据。
        JSONObject oldPayload = JSON.parseObject(row.getString("oldPayload"));
        JSONObject newPayload = JSON.parseObject(row.getString("newPayload"));
        return oldPayload.entrySet().stream().allMatch(entry -> newPayload.containsKey(entry.getKey())
                && Objects.equals(JSON.toJSONString(entry.getValue()), JSON.toJSONString(newPayload.get(entry.getKey()))));
    }

    private static boolean layer(Map<Long, JSONObject> sources, JSONObject row) {
        JSONObject source = sources.get(row.getLong("id"));
        return source != null && originalValues(source, row, List.of("originalQuantity", "originalAmount", "unitCost"))
                && same(source.get("version"), row.get("oldVersion"))
                && same(source.get("quantity"), row.get("oldQuantity"))
                && same(source.get("amount"), row.get("oldAmount")) && same(row.get("oldAmount"), row.get("newAmount"))
                && nonnegative(row.get("newQuantity"));
    }

    private static boolean pool(Map<Long, JSONObject> sources, JSONObject row) {
        JSONObject source = sources.get(row.getLong("id"));
        return source != null && same(source.get("version"), row.get("oldVersion"))
                && same(source.get("quantity"), row.get("oldQuantity"))
                && same(source.get("amount"), row.get("oldAmount")) && same(row.get("oldAmount"), row.get("newAmount"))
                && same(source.get("averageUnitCost"), row.get("averageUnitCost"))
                && nonnegative(row.get("newQuantity"))
                // 不重算平均单价；只有数量未变或本就是零金额零单价时才能保持池口径一致。
                && (same(row.get("oldQuantity"), row.get("newQuantity"))
                || same(row.get("oldAmount"), 0) && same(row.get("averageUnitCost"), 0));
    }

    private static boolean emptyPool(JSONObject before, Map<Long, JSONObject> sources, JSONObject row) {
        JSONObject source = sources.get(row.getLong("sourceId"));
        if (source == null || !same(source.get("version"), row.get("sourceVersion"))
                || !same(row.get("quantity"), 0) || !same(row.get("amount"), 0)
                || !same(source.get("costScopeType"), 0) || !same(row.get("costScopeType"), 1)
                || !originalValues(source, row, List.of("pdId", "skuPdId", "warehouseType", "costMethod"))
                || !Objects.equals(source.getString("currency"), row.getString("currency"))
                || row.getLong("newId") == null || row.getLong("newId") <= 0) {
            return false;
        }
        // 新池不得搬运原池金额，只允许缺失的零量零额专项维度。
        return rows(before, "pools").stream().noneMatch(pool -> sameScope(pool, row))
                && rows(before, "deletedPools").stream().noneMatch(pool -> sameScope(pool, row));
    }

    private static boolean sameScope(JSONObject left, JSONObject right) {
        return List.of("costMethod", "costScopeType", "orderType", "orderId", "orderLineId").stream()
                .allMatch(field -> same(left.get(field), right.get(field)));
    }

    private static boolean originalValues(JSONObject source, JSONObject row, List<String> fields) {
        return fields.stream().allMatch(field -> same(source.get(field), row.get(field)));
    }

    private static List<JSONObject> rows(JSONObject source, String field) {
        return source.getJSONArray(field) == null ? List.of() : source.getJSONArray(field).toJavaList(JSONObject.class);
    }

    private static boolean nonnegative(Object value) {
        return value != null && new BigDecimal(value.toString()).signum() >= 0;
    }

    private static boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }
}
