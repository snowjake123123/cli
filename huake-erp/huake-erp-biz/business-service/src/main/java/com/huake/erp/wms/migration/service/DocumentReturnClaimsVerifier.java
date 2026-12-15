package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;

/**
 * 核对本页退货批次写入在同销售来源兄弟单上的完整已确认占用投影。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
final class DocumentReturnClaimsVerifier {
    private static final List<String> CLAIM_FIELDS = List.of("id", "batchKey", "pdId", "skuPdId", "systemBatchNo",
            "systemBatchType", "externalBatchNo", "productionDate", "expiryDate", "quantity", "version");

    private DocumentReturnClaimsVerifier() {
    }

    /**
     * 只承认本页明确计划引起的投影变化；外部新增、删除、状态或任意字段变化仍使整页回滚。
     */
    static void verify(Map<String, List<Map<String, Object>>> before, List<Map<String, Object>> actual,
                       List<DocumentRepairPlan> plans) {
        List<Map<String, Object>> original = before.getOrDefault("claims", List.of());
        requireCovered(original);
        requireCovered(actual);
        List<Map<String, Object>> changedBatches = new ArrayList<>();
        for (DocumentRepairPlan plan : plans) {
            changedBatches.addAll(plan.getBatchUpdates().stream().map(DocumentRepairChange::after).toList());
            for (Map<String, Object> insert : plan.getBatchInserts()) {
                Map<String, Object> inserted = new LinkedHashMap<>(insert);
                // insertBatches 固定以版本0插入，不能用写后查询结果反推期望值。
                inserted.put("version", 0L);
                changedBatches.add(inserted);
            }
        }
        Set<Long> changedIds = changedBatches.stream().map(row -> id(row, "id")).collect(Collectors.toSet());
        List<Map<String, Object>> expected = new ArrayList<>(original.stream()
                .filter(row -> !changedIds.contains(id(row, "id"))).toList());
        List<Map<String, Object>> targets = before.getOrDefault("targets", List.of());
        for (Map<String, Object> batch : changedBatches) {
            List<Map<String, Object>> parents = DocumentRepairData.rows(targets, "id", id(batch, "billId"));
            if (parents.size() != 1 || batch.get("id") == null) {
                throw new IllegalStateException("REPAIR_SOURCE_BATCH_REFERENCE_UNRESOLVED");
            }
            Map<String, Object> parent = parents.get(0);
            if (!Objects.equals(id(parent, "billStatus"), 3L)) {
                continue;
            }
            for (Map<String, Object> target : targets) {
                if (sameSale(parent, target)) {
                    Map<String, Object> claim = DocumentRepairData.project(batch, CLAIM_FIELDS);
                    claim.put("targetId", id(target, "id"));
                    claim.put("claimBillId", id(parent, "id"));
                    claim.put("parentStatus", parent.get("billStatus"));
                    claim.put("parentUpdateTime", parent.get("updateTime"));
                    expected.add(claim);
                    requireCovered(expected);
                }
            }
        }
        if (expected.size() != actual.size()) {
            throw new IllegalStateException("REPAIR_POSTCHECK_OBJECT_SET_CHANGED");
        }
        if (!Objects.equals(multiset(expected), multiset(actual))) {
            throw new IllegalStateException("REPAIR_POSTCHECK_UNRELATED_FIELDS_CHANGED");
        }
    }

    /**
     * 与 returnClaims 的关联条件保持一致；SQL 等值关联不把两个空来源视为相同。
     */
    private static boolean sameSale(Map<String, Object> parent, Map<String, Object> target) {
        return !Objects.equals(id(parent, "id"), id(target, "id"))
                && List.of("tenantId", "orgId", "saleType", "saleId").stream().allMatch(key ->
                parent.get(key) != null && Objects.equals(id(parent, key), id(target, key)));
    }

    private static void requireCovered(List<Map<String, Object>> claims) {
        if (claims == null || claims.size() > 10000) {
            throw new IllegalStateException("SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
        }
    }

    /**
     * 保留重复行及全部字段，兼容 MyBatis 对 SQL NULL 的省略映射，不依赖查询行顺序。
     */
    private static Map<Map<String, String>, Long> multiset(List<Map<String, Object>> claims) {
        Map<Map<String, String>, Long> result = new LinkedHashMap<>();
        for (Map<String, String> row : DocumentRepairData.canonical(claims)) {
            row.values().removeIf(Objects::isNull);
            result.merge(row, 1L, Long::sum);
        }
        return result;
    }
}
