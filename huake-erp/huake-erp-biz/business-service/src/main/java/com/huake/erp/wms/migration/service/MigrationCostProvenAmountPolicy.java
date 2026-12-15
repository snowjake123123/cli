package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.service.inv.InventoryCostConsumptionEvidenceService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 完整历史算法证明的金融写入准入，逐行绑定原像及已签订正结果，不以组内净额代替证明。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
public final class MigrationCostProvenAmountPolicy {
    private static final MigrationDigestService DIGEST = new MigrationDigestService();

    private MigrationCostProvenAmountPolicy() {
    }

    /**
     * 仅放行完整组规划器已证明、原事实摘要及所有写集均未变化的算法阶段计划。
     *
     * @param plan 原规划结果
     * @return 是否允许确证金额CAS
     */
    public static boolean permits(MigrationCostRepairPlan plan) {
        if (!Objects.equals(plan.getResult().getStatus(), 6) || !Objects.equals(plan.getResult().getStep(), 2)
                || !List.of("COST_SCOPE_HISTORY_REPAIRABLE", "COST_ALGORITHM_VALUATION_DIFFERENCE")
                .contains(plan.getResult().getReasonCode()) || plan.getResult().getBeforePayload() == null
                || plan.getResult().getAfterPayload() == null || !plan.getLayerInserts().isEmpty()
                || !plan.getEvidenceUpdates().isEmpty() || !plan.getLayerSourceUpdates().isEmpty()) {
            return false;
        }
        JSONObject before = JSON.parseObject(plan.getResult().getBeforePayload());
        // 同次准入中的原像不变；整组摘要只计算一次，逐条订正仍绑定该完整摘要。
        String beforeDigest = DIGEST.digest(before);
        if (!Objects.equals(plan.getResult().getEvidenceDigest(), beforeDigest)
                || !Objects.equals(plan.getResult().getTargetId(), before.getLong("targetId")) || !completeWrites(plan)) {
            return false;
        }
        Map<Long, JSONObject> settlements = uniqueSources(before, "settlements");
        Map<Long, JSONObject> layers = uniqueSources(before, "layers");
        Map<Long, JSONObject> pools = uniqueSources(before, "pools");
        return transitUpdates(before, plan)
                && plan.getSettlementUpdates().stream().map(JSONObject::new).allMatch(row -> settlement(settlements, row, beforeDigest))
                && plan.getLayerUpdates().stream().map(JSONObject::new).allMatch(row -> balance(layers, row, "layers"))
                && plan.getPoolUpdates().stream().map(JSONObject::new).allMatch(row -> balance(pools, row, "pools"))
                && plan.getPoolInserts().stream().map(JSONObject::new).allMatch(row -> poolInsert(before, pools, row));
    }

    /**
     * 在途写集必须再次从未纠正原像完整证明，不能仅凭计划中的已证标记放行。
     */
    private static boolean transitUpdates(JSONObject before, MigrationCostRepairPlan plan) {
        try {
            return DIGEST.digest(plan.getTransitIdentityUpdates())
                    .equals(DIGEST.digest(MigrationTransitIdentityRepairPlanner.updates(before)));
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * 保金额与金融入口共同核完整写集，不能删除整类金额变化后降级走保金额路径。
     */
    static boolean completeWrites(MigrationCostRepairPlan plan) {
        if (plan.getResult().getAfterPayload() == null) {
            return false;
        }
        JSONObject after = JSON.parseObject(plan.getResult().getAfterPayload());
        Map<String, List<Map<String, Object>>> writes = Map.of("settlementUpdates", plan.getSettlementUpdates(),
                "layerUpdates", plan.getLayerUpdates(), "poolUpdates", plan.getPoolUpdates(), "poolInserts", plan.getPoolInserts(),
                "transitIdentityUpdates", plan.getTransitIdentityUpdates());
        for (Map.Entry<String, List<Map<String, Object>>> entry : writes.entrySet()) {
            List<Map<String, Object>> rows = entry.getValue();
            Object declared = after.getOrDefault(entry.getKey(), List.of());
            if (!DIGEST.digest(rows).equals(DIGEST.digest(declared))
                    || rows.stream().map(JSONObject::new).map(row -> row.getLong(entry.getKey().equals("poolInserts")
                    ? "newId" : entry.getKey().equals("transitIdentityUpdates") ? "transitId" : "id"))
                    .distinct().count() != rows.size()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 给批量CAS复制原始行，不改动已固化计划和摘要。
     *
     * @param plan 完整组计划
     * @param rows 已允许写集
     * @param table 原像集合名
     * @param insert 是否新增池
     * @return 携带原像的独立写入行
     */
    public static List<Map<String, Object>> bind(MigrationCostRepairPlan plan, List<Map<String, Object>> rows,
                                                  String table, boolean insert) {
        if (rows.isEmpty()) {
            return List.of();
        }
        JSONObject before = JSON.parseObject(plan.getResult().getBeforePayload());
        // 同表原像只转换和索引一次，避免每条写入都扫描完整账组；歧义ID仍视为无唯一原像。
        Map<Long, JSONObject> sources = uniqueSources(before, table);
        return rows.stream().map(value -> {
            JSONObject row = new JSONObject(value);
            Long id = row.getLong(insert ? "sourceId" : "id");
            row.put("cas", sources.get(id));
            return (Map<String, Object>) row;
        }).toList();
    }

    /**
     * 与在线成本引用一致保留六位算法单位成本；展示价格由独立业务差异审计处理。
     *
     * @param amount 确证系统金额
     * @param quantity 原业务数量
     * @return 六位单位成本，零量池固定为零
     */
    public static BigDecimal unitCost(BigDecimal amount, BigDecimal quantity) {
        return quantity.signum() == 0 ? BigDecimal.ZERO : amount.divide(quantity, 6, RoundingMode.HALF_UP);
    }

    private static boolean settlement(Map<Long, JSONObject> sources, JSONObject row, String beforeDigest) {
        JSONObject source = sources.get(row.getLong("id"));
        if (source == null || !same(source.get("amount"), row.get("oldAmount"))
                || !same(source.get("version"), row.get("oldVersion")) || !nonnegative(row.get("newAmount"))
                || !sameNullable(source.get("costVarianceAmount"), row.get("newVariance"))
                || !Objects.equals(source.getString("payload"), row.getString("oldPayload"))
                || !List.of("quantity", "originalBusinessAmount", "costVarianceAmount", "costMethod", "costResultVersion",
                "replayBatchId", "movementId", "movementDetailId", "outboundId", "settlementType", "costScopeType",
                "orderType", "orderId", "orderLineId").stream().allMatch(key -> sameNullable(source.get(key), row.get(key)))
                || !Objects.equals(source.getString("factKey"), row.getString("factKey"))) {
            return false;
        }
        JSONObject oldPayload = JSON.parseObject(row.getString("oldPayload"));
        JSONObject payload = JSON.parseObject(row.getString("newPayload"));
        JSONObject correction = payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        if (correction == null || !List.of(1, 2).contains(correction.getInteger("schemaVersion"))) {
            return false;
        }
        JSONObject unsigned = new JSONObject(correction);
        unsigned.remove("correctionDigest");
        return Objects.equals(correction.getString("correctionDigest"), DIGEST.digest(unsigned))
                && Objects.equals(correction.getString("inputDigest"), beforeDigest)
                && same(correction.get("settlementId"), row.get("id"))
                && same(correction.get("originalAmount"), row.get("oldAmount"))
                && same(correction.get("algorithmAmount"), row.get("newAmount"))
                && sameNullable(correction.get("originalVariance"), source.get("costVarianceAmount"))
                && same(correction.get("algorithmAmountDifference"), row.getBigDecimal("newAmount").subtract(row.getBigDecimal("oldAmount")))
                && oldPayload.entrySet().stream().filter(entry -> !InventoryCostConsumptionEvidenceService.PROOF_FIELD.equals(entry.getKey()))
                .allMatch(entry -> payload.containsKey(entry.getKey()) && DIGEST.digest(entry.getValue()).equals(DIGEST.digest(payload.get(entry.getKey()))));
    }

    private static boolean balance(Map<Long, JSONObject> sources, JSONObject row, String table) {
        JSONObject source = sources.get(row.getLong("id"));
        return source != null && same(source.get("version"), row.get("oldVersion"))
                && same(source.get("quantity"), row.get("oldQuantity")) && same(source.get("amount"), row.get("oldAmount"))
                && nonnegative(row.get("newQuantity")) && nonnegative(row.get("newAmount"))
                && (row.getBigDecimal("newQuantity").signum() != 0 || row.getBigDecimal("newAmount").signum() == 0)
                && (!table.equals("pools") || source.getBigDecimal("averageUnitCost") != null)
                && (!table.equals("layers") || List.of("originalQuantity", "originalAmount", "unitCost")
                .stream().allMatch(key -> same(source.get(key), row.get(key))));
    }

    private static boolean poolInsert(JSONObject before, Map<Long, JSONObject> sources, JSONObject row) {
        JSONObject source = sources.get(row.getLong("sourceId"));
        return source != null && same(source.get("version"), row.get("sourceVersion"))
                && row.getLong("newId") != null && row.getLong("newId") > 0
                && same(source.get("costScopeType"), 0) && same(row.get("costScopeType"), 1)
                && source.getBigDecimal("averageUnitCost") != null
                && nonnegative(row.get("quantity")) && nonnegative(row.get("amount"))
                && (row.getBigDecimal("quantity").signum() != 0 || row.getBigDecimal("amount").signum() == 0)
                && List.of("pdId", "skuPdId", "warehouseType", "costMethod").stream().allMatch(key -> same(source.get(key), row.get(key)))
                && Objects.equals(source.getString("currency"), row.getString("currency"))
                && List.of("pools", "deletedPools").stream().flatMap(field -> rows(before, field).stream())
                .noneMatch(pool -> same(pool.get("id"), row.get("newId")) || List.of("costMethod", "costScopeType", "orderType", "orderId", "orderLineId")
                .stream().allMatch(key -> same(pool.get(key), row.get(key))));
    }

    /** 同一原像ID出现多次时不入索引，保持唯一来源门禁。索引仅供本次校验使用。 */
    static Map<Long, JSONObject> uniqueSources(JSONObject before, String... fields) {
        Map<Long, JSONObject> sources = new HashMap<>();
        Set<Long> duplicates = new HashSet<>();
        for (String field : fields) {
            for (JSONObject source : rows(before, field)) {
                Long id = source.getLong("id");
                if (id == null) {
                    continue;
                }
                if (sources.putIfAbsent(id, source) != null) {
                    duplicates.add(id);
                }
            }
        }
        duplicates.forEach(sources::remove);
        return sources;
    }

    private static List<JSONObject> rows(JSONObject before, String field) {
        return before.getJSONArray(field) == null ? List.of() : before.getJSONArray(field).toJavaList(JSONObject.class);
    }

    private static boolean nonnegative(Object value) {
        return value != null && new BigDecimal(value.toString()).signum() >= 0;
    }

    private static boolean sameNullable(Object left, Object right) {
        return left == null && right == null || same(left, right);
    }

    private static boolean same(Object left, Object right) {
        return left != null && right != null && new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
    }
}
