package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.dao.MigrationSkuSnapshotScopeRepairMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;
import static com.huake.erp.wms.migration.model.DocumentRepairData.rows;

/**
 * SKU快照租户元数据的证据计划，业务仍通过原租户组织关联，不迁移真实他租户商品。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentSkuSnapshotRepairService {
    private static final Set<String> COVERED_TABLES = Set.of(
            "biz_product_sku_snapshot",
            "biz_after_sales_order_product",
            "biz_after_sales_order_product_sku",
            "biz_ecommerce_order_product_sku",
            "biz_ecommerce_outbound_product_sku",
            "biz_factory_invoice_product",
            "biz_inventory_reminder_product",
            "biz_product_sku_snapshot_version",
            "biz_production_material",
            "biz_production_order_product",
            "biz_purchase_order_product",
            "biz_purchase_order_product_version",
            "biz_sale_return_product_sku",
            "biz_supply_plan_product_old",
            "biz_supply_plan_product_sku",
            "biz_supply_return_batch",
            "biz_supply_return_product",
            "fms_invoice_notification_product",
            "fms_output_invoice_relation_order_product",
            "pm_outsourcing_entry_product",
            "pm_outsourcing_issue_material",
            "pm_outsourcing_order_material",
            "pm_outsourcing_order_product",
            "pm_outsourcing_outbound_material",
            "pm_outsourcing_packing_material",
            "pm_production_entry_product",
            "pm_production_return_entry_product",
            "wms_entry_product",
            "wms_in_quality_inspection_product",
            "wms_invoice_product_old",
            "wms_invoice_product_sku",
            "wms_out_quality_inspection_product_old",
            "wms_out_quality_inspection_product_sku",
            "wms_outbound_delivery_product_sku",
            "wms_packing_product_sku",
            "wms_return_outbound_delivery_product",
            "wms_sale_return_entry_product");
    private final MigrationSkuSnapshotScopeRepairMapper mapper;

    /**
     * 在对象循环外批量加载快照、引用和覆盖范围，写后使用同一ID集合复核。
     *
     * @param data 整页本地快照
     */
    public void load(Map<String, List<Map<String, Object>>> data) {
        List<Long> ids = data.get("skus").stream().map(row -> id(row, "skuSnapshotId"))
                .filter(Objects::nonNull).distinct().sorted().toList();
        data.put("snapshotScopes", ids.isEmpty() ? List.of() : mapper.snapshots(ids));
        data.put("snapshotReferences", ids.isEmpty() ? List.of() : mapper.references(ids));
        data.put("snapshotReferenceTables", mapper.referenceTables().stream()
                .map(name -> Map.<String, Object>of("tableName", name)).toList());
    }

    /**
     * 仅保留本对象直接引用的快照证据，不扩大到整个组织的历史错租户记录。
     *
     * @param data  完整本页数据
     * @param local 单据数据
     */
    public void select(Map<String, List<Map<String, Object>>> data, Map<String, List<Map<String, Object>>> local) {
        Set<Long> ids = local.get("skus").stream().map(row -> id(row, "skuSnapshotId")).collect(Collectors.toSet());
        local.put("snapshotScopes", data.get("snapshotScopes").stream().filter(row -> ids.contains(id(row, "id"))).toList());
        local.put("snapshotReferences", data.get("snapshotReferences").stream()
                .filter(row -> ids.contains(id(row, "skuSnapshotId"))).toList());
        local.put("snapshotReferenceTables", data.get("snapshotReferenceTables"));
        local.put("snapshotOverflow", data.get("snapshotScopes").size() > 10000 || data.get("snapshotReferences").size() > 10000
                ? List.of(Map.of("overflow", true)) : List.of());
    }

    /**
     * 证明组织、SPU、商品SKU、原销售单及全部反向引用一致才允许只纠正tenant。
     *
     * @param target 退货单身份
     * @param local  本单完整证据
     * @return 去重快照修订计划
     */
    public List<DocumentRepairChange> changes(Map<String, Object> target, Map<String, List<Map<String, Object>>> local) {
        List<DocumentRepairChange> result = new ArrayList<>();
        for (Map<String, Object> snapshot : local.get("snapshotScopes")) {
            if (Objects.equals(id(snapshot, "tenantId"), id(target, "tenantId"))) {
                continue;
            }
            requireProof(target, snapshot, local);
            Map<String, Object> next = new LinkedHashMap<>(snapshot);
            next.put("tenantId", id(target, "tenantId"));
            result.add(new DocumentRepairChange(snapshot, next));
        }
        return result;
    }

    private void requireProof(Map<String, Object> target, Map<String, Object> snapshot,
                              Map<String, List<Map<String, Object>>> local) {
        Long tenant = id(target, "tenantId");
        Long org = id(target, "orgId");
        boolean covered = local.get("snapshotReferenceTables").stream()
                .map(row -> row.get("tableName").toString()).collect(Collectors.toSet()).equals(COVERED_TABLES);
        boolean identity = tenant != null && org != null && id(snapshot, "pdId") != null
                && id(snapshot, "skuPdId") != null && Objects.equals(id(snapshot, "pdId"), id(snapshot, "masterPdId"))
                && List.of(12L, 13L).contains(Objects.requireNonNullElse(id(snapshot, "saleType"), 0L));
        for (String field : List.of("spuTenantId", "masterTenantId", "organizationTenantId", "saleTenantId")) {
            identity &= Objects.equals(tenant, id(snapshot, field));
        }
        for (String field : List.of("orgId", "spuOrgId", "masterOrgId", "saleOrgId")) {
            identity &= Objects.equals(org, id(snapshot, field));
        }
        List<Map<String, Object>> refs = rows(local.get("snapshotReferences"), "skuSnapshotId", id(snapshot, "id"));
        boolean references = !refs.isEmpty() && refs.stream().allMatch(row -> Objects.equals(tenant, id(row, "tenantId"))
                && Objects.equals(tenant, id(row, "rowTenantId")) && Objects.equals(org, id(row, "orgId")));
        boolean products = rows(local.get("products"), "skuSnapshotId", id(snapshot, "id")).stream()
                .allMatch(row -> Objects.equals(id(row, "spuSnapshotId"), id(snapshot, "spuSnapshotId")));
        if (!covered || !local.get("snapshotOverflow").isEmpty() || !identity || !references || !products) {
            throw new IllegalStateException("SALE_RETURN_SNAPSHOT_SCOPE_REPAIR_UNPROVEN");
        }
    }

    /**
     * 按已证明的目标快照模拟严格JOIN结果，仅供计划和独立验后预期，不先写库。
     *
     * @param data    原快照
     * @param changes 已证明修订
     * @return 新集合，原审计前像不变
     */
    public Map<String, List<Map<String, Object>>> normalized(Map<String, List<Map<String, Object>>> data,
                                                             List<DocumentRepairChange> changes) {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>(data);
        Map<Long, Map<String, Object>> snapshots = changes.stream()
                .collect(Collectors.toMap(change -> id(change.before(), "id"), DocumentRepairChange::after));
        for (String key : List.of("skus", "products", "snapshotScopes")) {
            result.put(key, data.getOrDefault(key, List.of()).stream().map(row -> {
                Map<String, Object> corrected = snapshots.get(id(row, key.equals("snapshotScopes") ? "id" : "skuSnapshotId"));
                if (corrected == null) {
                    return row;
                }
                if (key.equals("snapshotScopes")) {
                    return corrected;
                }
                Map<String, Object> copy = new LinkedHashMap<>(row);
                copy.put("pdId", corrected.get("pdId"));
                copy.put("skuPdId", corrected.get("skuPdId"));
                copy.remove("identityIssue");
                copy.remove("snapshotTenantId");
                copy.remove("snapshotOrgId");
                return copy;
            }).toList());
        }
        // MyBatis Map可能省略NULL列；两侧统一空列表示，不把投影差异误报成业务变化。
        for (String key : List.of("skus", "products", "snapshotScopes")) {
            result.put(key, result.get(key).stream().map(row -> {
                Map<String, Object> copy = new LinkedHashMap<>(row);
                copy.values().removeIf(Objects::isNull);
                return copy;
            }).toList());
        }
        return result;
    }

    /**
     * 同页共享快照一次CAS，目标不一致属于程序或来源冲突，整页回滚。
     *
     * @param plans 本页可写计划
     * @return 唯一快照修订
     */
    public List<DocumentRepairChange> uniqueChanges(List<DocumentRepairPlan> plans) {
        Map<Long, DocumentRepairChange> unique = new LinkedHashMap<>();
        for (DocumentRepairPlan plan : plans) {
            for (DocumentRepairChange change : plan.getSnapshotUpdates()) {
                DocumentRepairChange previous = unique.putIfAbsent(id(change.before(), "id"), change);
                if (previous != null && (!DocumentRepairData.same(previous.before(), change.before(), change.before().keySet().stream().toList())
                        || !DocumentRepairData.same(previous.after(), change.after(), change.after().keySet().stream().toList()))) {
                    throw new IllegalStateException("REPAIR_SHARED_SNAPSHOT_PLAN_CONFLICT");
                }
            }
        }
        return new ArrayList<>(unique.values());
    }

    /**
     * 阻塞对象依赖的快照不能被同页其他对象修掉，保留预检身份和整体证据。
     *
     * @param plans 本页全部计划
     */
    public void protectSharedSnapshots(List<DocumentRepairPlan> plans) {
        Set<Long> blocked = plans.stream().filter(plan -> plan.getItem().getStatus() == 3)
                .flatMap(plan -> plan.getLocal().getOrDefault("snapshotScopes", List.of()).stream())
                .map(row -> id(row, "id")).collect(Collectors.toSet());
        boolean advanced;
        do {
            advanced = false;
            for (DocumentRepairPlan plan : plans) {
                if (plan.getItem().getStatus() == 6 && plan.getSnapshotUpdates().stream()
                        .anyMatch(change -> blocked.contains(id(change.before(), "id")))) {
                    plan.getItem().setStatus(3);
                    plan.getItem().setReasonCode("REPAIR_SHARED_SNAPSHOT_DEPENDENCY_BLOCKED");
                    plan.getIssues().add(DocumentRepairDiagnostics.issue("REPAIR_SHARED_SNAPSHOT_DEPENDENCY_BLOCKED",
                            plan.getTarget(), "snapshotScopes", null, null, "共享快照关联的其他对象未通过，重新预检完整依赖。"));
                    plan.getLocal().get("snapshotScopes").forEach(row -> blocked.add(id(row, "id")));
                    advanced = true;
                }
            }
        } while (advanced);
    }

    /**
     * 由调用者页声明式事务提交；不新开事务，不新增行锁查询。
     *
     * @param task    操作范围
     * @param changes 已去重修订
     */
    public void write(InventoryRepairTask task, List<DocumentRepairChange> changes) {
        if (!changes.isEmpty() && mapper.updateSnapshots(task, changes) != changes.size()) {
            throw new IllegalStateException("REPAIR_SNAPSHOT_SCOPE_CAS_FAILED");
        }
    }
}
