package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;
import static com.huake.erp.wms.migration.model.DocumentRepairData.quantity;
import static com.huake.erp.wms.migration.model.DocumentRepairData.rows;
import static com.huake.erp.wms.migration.model.DocumentRepairData.same;

/**
 * 退货补修的纯计算，完成单依据净实收，待入库依据可退来源按 FIFO 补差。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
public class DocumentReturnRepairPlanner {
    private static final List<String> BATCH_FIELDS = List.of("skuRowId", "batchKey", "pdId", "skuPdId",
            "systemBatchNo", "systemBatchType", "externalBatchNo", "productionDate", "expiryDate", "quantity");
    private static final List<String> IDENTITY_FIELDS = List.of("pdId", "skuPdId", "systemBatchNo",
            "systemBatchType", "externalBatchNo", "productionDate", "expiryDate");
    private static final List<String> SOURCE_FIELDS = List.of("sourceBatchId", "batchKey", "systemBatchNo",
            "systemBatchType", "externalBatchNo", "productionDate", "expiryDate");

    /**
     * 计算完成退货的整单实收批次和所有相关入库产品行的补链；不做数据库访问。
     *
     * @param target   退货单
     * @param data     本单已批量装载快照
     * @param evidence 全部完成入库产品行净实收
     * @return 完整计划，任何歧义抛出后整单不写
     */
    public DocumentRepairPlan completed(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                                        List<Map<String, Object>> evidence) {
        DocumentRepairPlan plan = new DocumentRepairPlan();
        List<Map<String, Object>> desired = new ArrayList<>();
        List<Map<String, Object>> issues = new ArrayList<>();
        List<Map<String, Object>> skus = data.get("skus");
        diagnoseUnmatchedReceipts(data.get("products"), evidence, issues);
        // 1. 每个 SKU 独立诊断；一个 SKU 证据不足不能隐藏其他 SKU 的问题。
        for (Map<String, Object> sku : skus) {
            try {
                List<Map<String, Object>> skuDesired = completedSku(target, sku, data.get("products"), evidence);
                desired.addAll(skuDesired);
                reconcileSku(plan, sku, skuDesired, data, evidence);
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, sku, "receiptSource", evidence);
                DocumentRepairDiagnostics.dependent(issues, sku, "batchAndProductPostcheck");
            }
        }
        if (skus.isEmpty() || desired.isEmpty() && issues.isEmpty()) {
            DocumentRepairDiagnostics.capture(issues, new IllegalStateException("SALE_RETURN_SOURCE_INCOMPLETE"),
                    target, "skus", data.get("skus"));
        }
        // 2. 保留整单唯一键约束，任何诊断失败都不返回部分写计划。
        diagnoseOrphanProducts(plan, data, desired, issues);
        checkGlobalBatchKeys(desired, issues, target);
        DocumentRepairDiagnostics.requireClean(issues);
        return plan;
    }

    private void diagnoseUnmatchedReceipts(List<Map<String, Object>> products, List<Map<String, Object>> evidence,
                                           List<Map<String, Object>> issues) {
        for (Map<String, Object> fact : evidence) {
            if (id(fact, "productId") == null || rows(products, "id", id(fact, "productId")).isEmpty()) {
                issues.add(DocumentRepairDiagnostics.issue("SALE_RETURN_UNMATCHED_RECEIPT_PRODUCT", fact,
                        "productId", fact.get("productId"), null,
                        "实收事实无法归属本单产品行，核对请求键和真实来源，不能忽略该事实计算净量。"));
                try {
                    DocumentRepairDiagnostics.requireValidSources(List.of(fact));
                } catch (IllegalStateException error) {
                    DocumentRepairDiagnostics.capture(issues, error, fact, "productId", null);
                }
                DocumentRepairDiagnostics.dependent(issues, fact, "receiptNetAndSourceBatch");
            }
        }
    }

    private List<Map<String, Object>> completedSku(Map<String, Object> target, Map<String, Object> sku,
                                                   List<Map<String, Object>> products, List<Map<String, Object>> evidence) {
        requireIdentity(sku);
        List<Map<String, Object>> skuProducts = rows(products, "skuSnapshotId", id(sku, "skuSnapshotId"));
        if (skuProducts.isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_ENTRY_PRODUCT_MISSING");
        }
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> product : skuProducts) {
            List<Map<String, Object>> facts = rows(evidence, "productId", id(product, "id"));
            try {
                requireIdentity(product);
                if (facts.isEmpty()) {
                    throw new IllegalStateException("SALE_RETURN_RECEIPT_SOURCE_MISSING");
                }
                for (Map<String, Object> fact : facts) {
                    try {
                        DocumentRepairDiagnostics.requireValidSources(List.of(fact));
                        addReceipt(target, sku, product, fact, grouped);
                    } catch (IllegalStateException error) {
                        DocumentRepairDiagnostics.capture(issues, error, product, "receiptSource", fact);
                        DocumentRepairDiagnostics.dependent(issues, product, "sourceBatchId");
                    }
                }
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, product, "receiptSource", facts);
                DocumentRepairDiagnostics.dependent(issues, product, "sourceBatchId");
            }
        }
        DocumentRepairDiagnostics.requireClean(issues);
        return new ArrayList<>(grouped.values());
    }

    private void addReceipt(Map<String, Object> target, Map<String, Object> sku, Map<String, Object> product,
                            Map<String, Object> fact, Map<String, Map<String, Object>> grouped) {
        List<Map<String, Object>> issues = new ArrayList<>();
        for (String field : List.of("pdId", "skuPdId")) {
            if (!same(product, fact, List.of(field))) {
                issues.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_IDENTITY_CONFLICT", product,
                        field, product.get(field), fact.get(field), "实收与产品行身份不一致，核对完整事实后重试预检。"));
            }
        }
        for (String field : List.of("receiptBatchKey", "systemBatchNo", "systemBatchType")) {
            if (fact.get(field) == null) {
                issues.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_IDENTITY_CONFLICT", product,
                        field, product.get(field), null, "实收来源缺少必要批次身份，补齐证据前不能生成批次。"));
            }
        }
        DocumentRepairDiagnostics.requireClean(issues);
        String key = "SRB-V2:116:" + target.get("id") + ":" + sku.get("pdId") + ":"
                + sku.get("skuPdId") + ":" + fact.get("receiptBatchKey");
        Map<String, Object> next = batch(target, sku, fact, quantity(fact));
        next.put("batchKey", key);
        Map<String, Object> old = grouped.putIfAbsent(key, next);
        if (old != null) {
            for (String field : IDENTITY_FIELDS) {
                if (!same(old, next, List.of(field))) {
                    issues.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_BATCH_IDENTITY_CONFLICT", product,
                            field, old.get(field), next.get(field), "同批次键的实收身份冲突，核对全部正逆事实。"));
                }
            }
            DocumentRepairDiagnostics.requireClean(issues);
            old.put("quantity", quantity(old).add(quantity(next)));
        }
    }

    /**
     * 待入库按已有有效选择扣减净需求，再按最早出库补缺，不重选正确批次。
     *
     * @param target     退货单
     * @param data       完整本地来源
     * @param candidates 已按 FIFO 稳定排序的 WMS 可退批次
     * @return 无业务写入的计划
     */
    public DocumentRepairPlan pending(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                                      List<Map<String, Object>> candidates) {
        // 混合单由统一总选择规划器处理，禁止其他调用方退回只计算待入库的算法。
        if (data.get("entries").stream().anyMatch(entry -> Objects.equals(id(entry, "billStatus"), 3L))) {
            throw new IllegalStateException("SALE_RETURN_MIXED_PENDING_DEMAND_UNPROVEN");
        }
        if (data.get("entries").stream().anyMatch(entry -> Objects.equals(id(entry, "billStatus"), 2L))) {
            throw new IllegalStateException("SALE_RETURN_PENDING_EXECUTION_UNCONFIRMED");
        }
        requireAliasGuard(data, candidates);
        DocumentRepairPlan plan = new DocumentRepairPlan();
        List<Map<String, Object>> desired = new ArrayList<>();
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> sku : data.get("skus")) {
            List<Map<String, Object>> available = candidates.stream().filter(candidate ->
                    same(sku, candidate, List.of("pdId", "skuPdId"))).toList();
            try {
                requireIdentity(sku);
                DocumentRepairDiagnostics.requireValidSources(available);
                List<Map<String, Object>> saved = rows(data.get("batches"), "skuRowId", id(sku, "id"));
                List<Map<String, Object>> skuDesired = pendingSku(target, sku, available, saved);
                desired.addAll(skuDesired);
                reconcileSku(plan, sku, skuDesired, data, null);
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, sku, "returnableSource", available);
                DocumentRepairDiagnostics.dependent(issues, sku, "batchAndProductPostcheck");
            }
        }
        if (data.get("skus").isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_MISSING");
        }
        diagnoseOrphanProducts(plan, data, desired, issues);
        checkGlobalBatchKeys(desired, issues, target);
        DocumentRepairDiagnostics.requireClean(issues);
        return plan;
    }

    /**
     * 混合单已由完整净实收和剩余选择统一证明；标准销售键用于在线已退聚合。
     *
     * @param target       整单身份
     * @param data         完整本地快照
     * @param desired      总选择量，包含已收及待收
     * @param productFacts 已收事实及经守恒证明的待收批次归属
     * @return 同一页事务内的批次和产品来源计划
     */
    public DocumentRepairPlan selection(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                                        List<Map<String, Object>> desired, List<Map<String, Object>> productFacts) {
        DocumentRepairPlan plan = new DocumentRepairPlan();
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> sku : data.get("skus")) {
            requireIdentity(sku);
            List<Map<String, Object>> selected = rows(desired, "skuRowId", id(sku, "id"));
            reconcileBatches(plan, selected, rows(data.get("batches"), "skuRowId", id(sku, "id")), true);
            sources(plan, rows(data.get("products"), "skuSnapshotId", id(sku, "skuSnapshotId")),
                    data.get("skus"), selected, productFacts);
        }
        diagnoseOrphanProducts(plan, data, desired, issues);
        checkGlobalBatchKeys(desired, issues, target);
        DocumentRepairDiagnostics.requireClean(issues);
        return plan;
    }

    private void reconcileSku(DocumentRepairPlan plan, Map<String, Object> sku, List<Map<String, Object>> desired,
                              Map<String, List<Map<String, Object>>> data, List<Map<String, Object>> evidence) {
        reconcileBatches(plan, desired, rows(data.get("batches"), "skuRowId", id(sku, "id")), false);
        sources(plan, rows(data.get("products"), "skuSnapshotId", id(sku, "skuSnapshotId")),
                data.get("skus"), desired, evidence);
    }

    private void diagnoseOrphanProducts(DocumentRepairPlan plan, Map<String, List<Map<String, Object>>> data,
                                        List<Map<String, Object>> desired, List<Map<String, Object>> issues) {
        for (Map<String, Object> batch : data.get("batches")) {
            if (rows(data.get("skus"), "id", id(batch, "skuRowId")).isEmpty()) {
                DocumentRepairDiagnostics.capture(issues, new IllegalStateException("SALE_RETURN_UNATTRIBUTED_EXISTING_BATCH"),
                        batch, "skuRowId", null);
            }
        }
        for (Map<String, Object> product : data.get("products")) {
            if (rows(data.get("skus"), "skuSnapshotId", id(product, "skuSnapshotId")).isEmpty()) {
                try {
                    sourceProduct(plan, product, data.get("skus"), desired, null);
                } catch (IllegalStateException error) {
                    DocumentRepairDiagnostics.capture(issues, error, product, "skuSnapshotId", null);
                }
            }
        }
    }

    private void checkGlobalBatchKeys(List<Map<String, Object>> desired, List<Map<String, Object>> issues,
                                      Map<String, Object> target) {
        if (desired.stream().map(row -> row.get("batchKey")).distinct().count() != desired.size()) {
            DocumentRepairDiagnostics.capture(issues, new IllegalStateException("SALE_RETURN_BATCH_UNIQUE_KEY_CONFLICT"),
                    target, "batchKey", desired.stream().map(row -> row.get("batchKey")).toList());
        }
    }

    /**
     * 判断本单是否确需将已保存空外部批次的0占位键规范为唯一实体键。
     *
     * @param data       本单完整快照
     * @param candidates 原销售可退批次
     * @return 是否需要额外查询入库请求及原始实收保护证据
     */
    public boolean requiresEmptyBatchAlias(Map<String, List<Map<String, Object>>> data,
                                           List<Map<String, Object>> candidates) {
        return data.get("batches").stream().anyMatch(saved -> candidates.stream()
                .noneMatch(candidate -> Objects.equals(candidate.get("batchKey"), saved.get("batchKey")))
                && candidates.stream().filter(candidate -> legacyEmptyBatchAlias(saved, candidate)).count() == 1);
    }

    /**
     * 只在旧键规范化时要求整单从未发送；空实收不能替代对冻结请求和未知结果的核查。
     */
    private void requireAliasGuard(Map<String, List<Map<String, Object>>> data,
                                   List<Map<String, Object>> evidence) {
        if (!requiresEmptyBatchAlias(data, evidence)) {
            return;
        }
        List<Map<String, Object>> entries = data.get("entries");
        List<Map<String, Object>> guards = evidence.stream()
                .filter(row -> Objects.equals(row.get("evidenceKind"), "emptyBatchAliasGuard")).toList();
        if (entries.isEmpty() || guards.size() != entries.size() || entries.stream().anyMatch(entry ->
                guards.stream().filter(guard -> Objects.equals(id(guard, "id"), id(entry, "id"))).count() != 1)) {
            throw new IllegalStateException("SALE_RETURN_ALIAS_REQUEST_COVERAGE_UNPROVEN");
        }
        for (Map<String, Object> guard : guards) {
            if (!Objects.equals(id(guard, "billStatus"), 1L)
                    || !Objects.toString(guard.get("wmsInboundOperationId"), "").isBlank()
                    || !Objects.equals(id(guard, "submitSagaExists"), 0L)) {
                throw new IllegalStateException("SALE_RETURN_ALIAS_REQUEST_HISTORY_UNPROVEN");
            }
            if (!Boolean.TRUE.equals(guard.get("receiptsChecked"))
                    || !Boolean.FALSE.equals(guard.get("hasReceiptHistory"))) {
                throw new IllegalStateException("SALE_RETURN_ALIAS_RECEIPT_HISTORY_UNPROVEN");
            }
        }
    }

    private List<Map<String, Object>> pendingSku(Map<String, Object> target, Map<String, Object> sku,
                                                 List<Map<String, Object>> candidates,
                                                 List<Map<String, Object>> saved) {
        List<Map<String, Object>> desired = new ArrayList<>();
        Map<String, BigDecimal> selected = new LinkedHashMap<>();
        if (candidates.stream().map(row -> row.get("batchKey")).distinct().count() != candidates.size()) {
            throw new IllegalStateException("SALE_RETURN_DUPLICATE_CANDIDATE_KEY");
        }
        for (Map<String, Object> old : saved) {
            List<Map<String, Object>> matches = candidates.stream().filter(candidate ->
                    Objects.equals(candidate.get("batchKey"), old.get("batchKey"))).toList();
            if (matches.isEmpty()) {
                // 空外部批次从0占位升级为实体ID时，仍以完整批次身份及同一系统批次唯一匹配。
                matches = candidates.stream().filter(candidate -> legacyEmptyBatchAlias(old, candidate)).toList();
            }
            if (matches.isEmpty() && saved.size() == 1 && candidates.size() == 1) {
                matches = candidates;
            }
            if (matches.size() != 1 || quantity(old).signum() <= 0) {
                throw new IllegalStateException("SALE_RETURN_SAVED_BATCH_SOURCE_AMBIGUOUS");
            }
            Map<String, Object> candidate = matches.get(0);
            String key = Objects.toString(candidate.get("batchKey"), "");
            if (key.isEmpty() || selected.containsKey(key) || quantity(old).compareTo(quantity(candidate)) > 0) {
                throw new IllegalStateException("SALE_RETURN_BATCH_QUANTITY_OR_KEY_CONFLICT");
            }
            selected.put(key, quantity(old));
            desired.add(batch(target, sku, candidate, quantity(old)));
        }
        BigDecimal remaining = quantity(sku).subtract(desired.stream().map(DocumentRepairData::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        if (remaining.signum() < 0) {
            throw new IllegalStateException("SALE_RETURN_EXISTING_QUANTITY_EXCEEDS_DEMAND");
        }
        for (Map<String, Object> candidate : candidates) {
            if (remaining.signum() == 0) {
                break;
            }
            String key = Objects.toString(candidate.get("batchKey"), "");
            BigDecimal room = quantity(candidate).subtract(selected.getOrDefault(key, BigDecimal.ZERO));
            if (key.isEmpty() || room.signum() <= 0) {
                continue;
            }
            BigDecimal amount = remaining.min(room);
            Map<String, Object> old = desired.stream().filter(row -> Objects.equals(row.get("batchKey"), key))
                    .findFirst().orElse(null);
            if (old == null) {
                desired.add(batch(target, sku, candidate, amount));
            } else {
                old.put("quantity", quantity(old).add(amount));
            }
            remaining = remaining.subtract(amount);
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("SALE_RETURN_RETURNABLE_QUANTITY_INSUFFICIENT");
        }
        return desired;
    }

    Map<String, Object> batch(Map<String, Object> target, Map<String, Object> sku,
                              Map<String, Object> source, BigDecimal amount) {
        Map<String, Object> row = new LinkedHashMap<>(DocumentRepairData.project(source, IDENTITY_FIELDS));
        row.put("billId", id(target, "id"));
        row.put("parentStatus", target.get("billStatus"));
        row.put("parentUpdateTime", target.get("updateTime"));
        row.put("skuRowId", id(sku, "id"));
        row.put("batchKey", source.get("batchKey"));
        row.put("quantity", amount);
        return row;
    }

    private void reconcileBatches(DocumentRepairPlan plan, List<Map<String, Object>> desired,
                                  List<Map<String, Object>> saved, boolean canonicalKey) {
        List<Map<String, Object>> unused = new ArrayList<>(saved);
        if (desired.stream().map(row -> row.get("batchKey")).distinct().count() != desired.size()) {
            throw new IllegalStateException("SALE_RETURN_BATCH_UNIQUE_KEY_CONFLICT");
        }
        for (Map<String, Object> row : desired) {
            List<Map<String, Object>> matches = unused.stream().filter(old ->
                    Objects.equals(id(old, "skuRowId"), id(row, "skuRowId"))
                            && Objects.equals(old.get("batchKey"), row.get("batchKey"))).toList();
            if (matches.isEmpty()) {
                matches = unused.stream().filter(old -> Objects.equals(id(old, "skuRowId"), id(row, "skuRowId"))
                        && sameBatch(old, row)).toList();
            }
            if (matches.size() > 1) {
                throw new IllegalStateException("SALE_RETURN_EXISTING_BATCH_AMBIGUOUS");
            }
            if (matches.isEmpty()) {
                List<Map<String, Object>> sameSku = unused.stream().filter(old ->
                        Objects.equals(id(old, "skuRowId"), id(row, "skuRowId"))).toList();
                long desiredSkuCount = desired.stream().filter(candidate ->
                        Objects.equals(id(candidate, "skuRowId"), id(row, "skuRowId"))).count();
                // 完整来源仅一个批次、现存同 SKU 也仅一行时，才足以纠正错误非空身份。
                if (sameSku.size() == 1 && desiredSkuCount == 1) {
                    matches = sameSku;
                } else {
                    plan.getBatchInserts().add(row);
                    continue;
                }
            }
            Map<String, Object> old = matches.get(0);
            unused.remove(old);
            row.put("id", id(old, "id"));
            // 已有稳定键正确且批次身份可证明时保留历史键；禁止仅因生成格式不同重写。
            if (!canonicalKey && sameBatch(old, row) && !legacyEmptyBatchAlias(old, row) && old.get("batchKey") != null
                    && !old.get("batchKey").toString().isBlank()) {
                row.put("batchKey", old.get("batchKey"));
                row.put("externalBatchNo", old.get("externalBatchNo"));
            }
            if (!same(old, row, BATCH_FIELDS)) {
                row.put("version", Objects.requireNonNullElse(id(old, "version"), 0L) + 1);
                plan.getBatchUpdates().add(new DocumentRepairChange(old, row));
            }
        }
        if (!unused.isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_UNATTRIBUTED_EXISTING_BATCH");
        }
    }

    private void sources(DocumentRepairPlan plan, List<Map<String, Object>> products,
                         List<Map<String, Object>> skus, List<Map<String, Object>> desired, List<Map<String, Object>> evidence) {
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> product : products) {
            try {
                sourceProduct(plan, product, skus, desired, evidence);
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, product, "sourceBatchId", desired);
            }
        }
        DocumentRepairDiagnostics.requireClean(issues);
    }

    private void sourceProduct(DocumentRepairPlan plan, Map<String, Object> product, List<Map<String, Object>> skus,
                               List<Map<String, Object>> desired, List<Map<String, Object>> evidence) {
        List<Map<String, Object>> matchingSkus = skus.stream().filter(sku ->
                Objects.equals(id(sku, "skuSnapshotId"), id(product, "skuSnapshotId"))).toList();
        if (matchingSkus.size() != 1) {
            throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_AMBIGUOUS");
        }
        List<Map<String, Object>> matching = rows(desired, "skuRowId", id(matchingSkus.get(0), "id"));
        if (evidence != null) {
            List<Map<String, Object>> facts = rows(evidence, "productId", id(product, "id"));
            if (!facts.isEmpty()) {
                matching = matching.stream().filter(row -> facts.stream().anyMatch(fact -> sameBatch(row, fact))).toList();
            }
        }
        if (matching.isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_SOURCE_BATCH_MISSING");
        }
        // 完成单在线详情已按原产品执行锚读取 WMS 实收；多批关系不能压成单个首批引用。
        if (matching.size() > 1 && Objects.equals(id(product, "parentStatus"), 3L) && evidence != null) {
            completedSources(plan, product, matching, evidence);
            return;
        }
        Map<String, Object> first = matching.stream().filter(row -> id(row, "id") != null
                && Objects.equals(id(row, "id"), id(product, "sourceBatchId"))).findFirst().orElse(null);
        if (first == null) {
            if (matching.size() != 1) {
                sourceAnchorConflict(product, matching, evidence);
            }
            first = matching.get(0);
        }
        Map<String, Object> next = new LinkedHashMap<>(product);
        next.put("sourceBatchId", id(first, "id"));
        next.put("batchKey", first.get("batchKey"));
        next.put("systemBatchNo", first.get("systemBatchNo"));
        next.put("systemBatchType", first.get("systemBatchType"));
        next.put("externalBatchNo", first.get("externalBatchNo"));
        next.put("productionDate", first.get("productionDate"));
        next.put("expiryDate", first.get("expiryDate"));
        // 新批次的关联由执行器生成主键后批量解析，预检只保存稳定身份。
        next.put("batchRef", first.get("skuRowId") + ":" + first.get("batchKey"));
        if (!same(product, next, SOURCE_FIELDS) || id(next, "sourceBatchId") == null) {
            plan.getProductUpdates().add(new DocumentRepairChange(product, next));
        }
    }

    /**
     * 复用既有产品到真实实收的多批关系，逐事实证明数量和原出库，保留历史产品主键。
     * 已完成单详情读取 WMS 实收；单来源字段置空，防止其他读取方把首批当作全部来源。
     */
    private void completedSources(DocumentRepairPlan plan, Map<String, Object> product,
                                  List<Map<String, Object>> matching, List<Map<String, Object>> evidence) {
        List<Map<String, Object>> facts = rows(evidence, "productId", id(product, "id"));
        BigDecimal total = facts.stream().map(DocumentRepairData::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        Object received = product.get("warehouseEntryCount");
        if (received == null || total.signum() <= 0 || total.compareTo(new BigDecimal(received.toString())) != 0) {
            sourceAnchorConflict(product, matching, evidence);
        }
        DocumentRepairDiagnostics.requireValidSources(facts);
        List<Map<String, Object>> sources = new ArrayList<>();
        for (Map<String, Object> fact : facts) {
            List<Map<String, Object>> batches = matching.stream().filter(batch -> sameBatch(batch, fact)).toList();
            if (batches.size() != 1 || quantity(fact).signum() <= 0
                    || !Boolean.TRUE.equals(fact.get("originalOutboundComplete"))
                    || !(fact.get("originalOutboundIds") instanceof List<?> originalIds) || originalIds.isEmpty()
                    || originalIds.stream().anyMatch(value -> value == null || !value.toString().matches("[1-9][0-9]{0,18}"))
                    || !Objects.equals(id(product, "warehouseId"), id(fact, "warehouseId"))
                    || Objects.toString(fact.get("receiptBatchKey"), "").isBlank()) {
                sourceAnchorConflict(product, matching, evidence);
            }
            Map<String, Object> batch = batches.get(0);
            Map<String, Object> source = new LinkedHashMap<>(DocumentRepairData.project(fact,
                    List.of("productId", "receiptBatchKey", "pdId", "skuPdId", "warehouseId", "positionId",
                            "systemBatchNo", "systemBatchType", "externalBatchNo", "productionDate", "expiryDate",
                            "quantity", "originalOutboundIds", "originalOutboundComplete")));
            // 同一真实批次允许保留已有空外批文本形态，审计引用与最终保存的批次字段保持一致。
            source.putAll(DocumentRepairData.project(batch, IDENTITY_FIELDS));
            source.put("sourceBatchId", id(batch, "id"));
            source.put("skuRowId", id(batch, "skuRowId"));
            source.put("batchKey", batch.get("batchKey"));
            source.put("batchRef", batch.get("skuRowId") + ":" + batch.get("batchKey"));
            sources.add(source);
        }
        // 对应集合必须覆盖全部目标批次，且本产品的每批净实收不得超过整单该批总量。
        for (Map<String, Object> batch : matching) {
            BigDecimal used = sources.stream().filter(source -> Objects.equals(source.get("batchKey"), batch.get("batchKey")))
                    .map(DocumentRepairData::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (used.signum() <= 0 || used.compareTo(quantity(batch)) > 0) {
                sourceAnchorConflict(product, matching, evidence);
            }
        }
        Map<String, Object> next = new LinkedHashMap<>(product);
        SOURCE_FIELDS.forEach(field -> next.put(field, null));
        if (!same(product, next, SOURCE_FIELDS)) {
            plan.getProductUpdates().add(new DocumentRepairChange(product, next));
        }
        plan.getCompletedProductSources().addAll(sources);
    }

    /**
     * 保留产品级多来源证据，拒绝以首批锚伪装完整归属，整单计划不会落库。
     */
    private void sourceAnchorConflict(Map<String, Object> product, List<Map<String, Object>> matching,
                                      List<Map<String, Object>> evidence) {
        List<Map<String, Object>> receipts = evidence == null ? List.of()
                : rows(evidence, "productId", id(product, "id"));
        List<String> receiptFields = List.of("productId", "receiptBatchKey", "pdId", "skuPdId", "warehouseId",
                "positionId", "systemBatchNo", "systemBatchType", "externalBatchNo", "productionDate", "expiryDate",
                "quantity", "originalOutboundIds", "originalOutboundComplete");
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("candidateBatches", matching.stream().map(row -> DocumentRepairData.project(row, BATCH_FIELDS)).toList());
        source.put("productReceipts", receipts.stream().map(row -> DocumentRepairData.project(row, receiptFields)).toList());
        source.put("receiptNetQuantity", receipts.stream().map(DocumentRepairData::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        DocumentRepairDiagnostics.requireClean(List.of(DocumentRepairDiagnostics.issue(
                "SALE_RETURN_SOURCE_BATCH_ANCHOR_AMBIGUOUS", product, "sourceBatchId",
                DocumentRepairData.project(product, List.of("sourceBatchId", "batchKey", "systemBatchNo",
                        "quantity", "warehouseEntryCount")), source,
                "同一历史产品行对应多个批次，须保留原产品及执行锚并补齐逐批数量关系及消费兼容；禁止首批兜底、拆历史产品行或重做入库。")));
    }

    /**
     * 识别同一系统批次的旧空外部批次键；只兼容末端0占位，不折叠其他来源身份。
     *
     * @param saved     已保存的退货批次
     * @param candidate 当前可退批次
     * @return 完整批次身份一致且仅空外部批次占位键不同
     */
    private boolean legacyEmptyBatchAlias(Map<String, Object> saved, Map<String, Object> candidate) {
        String oldKey = Objects.toString(saved.get("batchKey"), "");
        String currentKey = Objects.toString(candidate.get("batchKey"), "");
        if (!oldKey.startsWith("SRB-V2:") || !oldKey.endsWith(":0") || oldKey.equals(currentKey)
                || !Objects.toString(candidate.get("externalBatchNo"), "").isEmpty()
                || !sameBatch(saved, candidate)) {
            return false;
        }
        // 键前缀包含源销售、产品、SKU和系统批次ID，禁止仅以相同批次号跨源匹配。
        String prefix = oldKey.substring(0, oldKey.lastIndexOf(':') + 1);
        if (!currentKey.startsWith(prefix)) {
            return false;
        }
        String externalId = currentKey.substring(prefix.length());
        return externalId.matches("[1-9][0-9]*");
    }

    /**
     * 仅空外部批次号采用空文本语义，其余字段及空批次候选的唯一性保持严格比较。
     */
    boolean sameBatch(Map<String, Object> left, Map<String, Object> right) {
        List<String> fields = IDENTITY_FIELDS.stream().filter(field -> !field.equals("externalBatchNo")).toList();
        return same(left, right, fields)
                && Objects.equals(Objects.toString(left.get("externalBatchNo"), ""),
                Objects.toString(right.get("externalBatchNo"), ""));
    }

    void requireIdentity(Map<String, Object> row) {
        if (row.get("identityIssue") != null) {
            throw new IllegalStateException(row.get("identityIssue").toString());
        }
        if (id(row, "pdId") == null || id(row, "skuPdId") == null || id(row, "skuSnapshotId") == null) {
            throw new IllegalStateException("SALE_RETURN_PRODUCT_IDENTITY_MISSING");
        }
    }
}
