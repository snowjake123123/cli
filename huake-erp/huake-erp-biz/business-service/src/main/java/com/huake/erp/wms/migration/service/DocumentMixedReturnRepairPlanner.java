package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import lombok.RequiredArgsConstructor;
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
 * 部分入库退货按净实收和未收需求重建总选择，禁止将质检拆单的原订单量重复相加。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentMixedReturnRepairPlanner {
    private final DocumentReturnRepairPlanner returnPlanner;

    /**
     * 判断是否同时存在已完成和未完成的有效入库单。
     *
     * @param data 本单快照
     * @return 是否需要统一总选择计划
     */
    public boolean isMixed(Map<String, List<Map<String, Object>>> data) {
        List<Map<String, Object>> entries = data.getOrDefault("entries", List.of());
        return entries.stream().anyMatch(row -> Objects.equals(id(row, "billStatus"), 3L))
                && entries.stream().anyMatch(row -> Objects.equals(id(row, "billStatus"), 1L)
                || Objects.equals(id(row, "billStatus"), 2L));
    }

    /**
     * 两个阶段使用同一选择总量和销售稳定键，写入保持所有库存和入库数量不变。
     *
     * @param target   退货单
     * @param data     本地完整身份、需求和其他已确认退货选择
     * @param evidence 净实收及原销售候选
     * @return 整单批次与产品来源计划
     */
    public DocumentRepairPlan plan(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                                   List<Map<String, Object>> evidence) {
        // 1. 不以未知执行结果或截断证据计算可退余额。
        DocumentRepairDiagnostics.requireValidSources(evidence);
        if (!data.getOrDefault("claimsOverflow", List.of()).isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
        }
        if (data.get("claims").stream().anyMatch(row -> id(row, "pdId") == null || id(row, "skuPdId") == null
                || row.get("systemBatchNo") == null || row.get("systemBatchType") == null || quantity(row).signum() <= 0)) {
            throw new IllegalStateException("SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
        }
        if (data.get("entries").stream().anyMatch(row -> Objects.equals(id(row, "billStatus"), 2L))) {
            throw new IllegalStateException("SALE_RETURN_MIXED_EXECUTION_UNCONFIRMED");
        }
        List<Map<String, Object>> receipts = evidence.stream()
                .filter(row -> Objects.equals(row.get("evidenceKind"), "receipt")).toList();
        for (Map<String, Object> receipt : receipts) {
            if (id(receipt, "productId") == null || rows(data.get("products"), "id", id(receipt, "productId")).size() != 1) {
                throw new IllegalStateException("SALE_RETURN_UNMATCHED_RECEIPT_PRODUCT");
            }
        }
        List<Map<String, Object>> desired = new ArrayList<>();
        List<Map<String, Object>> productFacts = new ArrayList<>(receipts);
        // 2. 每SKU证明已收、未收和批次归属，再复用原批量CAS计划。
        for (Map<String, Object> sku : data.get("skus")) {
            desired.addAll(selection(target, sku, data, evidence, productFacts));
        }
        if (desired.isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_MISSING");
        }
        log.debug("混合退货来源守恒通过，billId={}，selectedBatches={}", target.get("id"), desired.size());
        return returnPlanner.selection(target, data, desired, productFacts);
    }

    private List<Map<String, Object>> selection(Map<String, Object> target, Map<String, Object> sku,
                                                Map<String, List<Map<String, Object>>> data, List<Map<String, Object>> evidence,
                                                List<Map<String, Object>> productFacts) {
        returnPlanner.requireIdentity(sku);
        List<Map<String, Object>> candidates = evidence.stream().filter(row ->
                Objects.equals(row.get("evidenceKind"), "candidate") && same(sku, row, List.of("pdId", "skuPdId"))).toList();
        String prefix = "SRB-V2:" + target.get("saleType") + ":" + target.get("saleId") + ":"
                + sku.get("pdId") + ":" + sku.get("skuPdId") + ":";
        if (candidates.isEmpty() || candidates.stream().anyMatch(row ->
                !Objects.toString(row.get("batchKey"), "").startsWith(prefix))
                || candidates.stream().map(row -> row.get("batchKey")).distinct().count() != candidates.size()) {
            throw new IllegalStateException("SALE_RETURN_SAVED_BATCH_SOURCE_AMBIGUOUS");
        }
        Map<String, BigDecimal> received = new LinkedHashMap<>();
        Map<String, BigDecimal> pending = new LinkedHashMap<>();
        for (Map<String, Object> claim : data.get("claims")) {
            if (same(sku, claim, List.of("pdId", "skuPdId"))) {
                unique(candidates, claim);
                if (quantity(claim).signum() <= 0) {
                    throw new IllegalStateException("SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
                }
            }
        }
        List<Map<String, Object>> products = rows(data.get("products"), "skuSnapshotId", id(sku, "skuSnapshotId"));
        if (products.isEmpty()) {
            throw new IllegalStateException("SALE_RETURN_ENTRY_PRODUCT_MISSING");
        }
        for (Map<String, Object> product : products) {
            returnPlanner.requireIdentity(product);
            List<Map<String, Object>> entries = rows(data.get("entries"), "id", id(product, "orderId"));
            if (entries.size() != 1 || (!Objects.equals(id(entries.get(0), "entryType"), 1L)
                    && !Objects.equals(id(entries.get(0), "entryType"), 3L))) {
                throw new IllegalStateException("SALE_RETURN_MIXED_EXECUTION_UNCONFIRMED");
            }
            if (!same(sku, product, List.of("pdId", "skuPdId"))) {
                throw new IllegalStateException("SALE_RETURN_RECEIPT_IDENTITY_CONFLICT");
            }
            List<Map<String, Object>> facts = rows(productFacts, "productId", id(product, "id"));
            if (Objects.equals(id(product, "parentStatus"), 3L)) {
                if (facts.isEmpty() || sum(facts).compareTo(amount(product, "warehouseEntryCount")) != 0) {
                    throw new IllegalStateException("SALE_RETURN_MIXED_QUANTITY_UNPROVEN");
                }
                for (Map<String, Object> fact : facts) {
                    Map<String, Object> candidate = unique(candidates, fact);
                    if (!provedOutbound(fact, candidate)) {
                        throw new IllegalStateException("SALE_RETURN_MIXED_ORIGINAL_OUTBOUND_UNPROVEN");
                    }
                    received.merge(candidate.get("batchKey").toString(), quantity(fact), BigDecimal::add);
                }
            } else {
                if (!Objects.equals(id(product, "parentStatus"), 1L) || !facts.isEmpty()
                        || amount(product, "unEntryCount").signum() < 0) {
                    throw new IllegalStateException("SALE_RETURN_MIXED_EXECUTION_UNCONFIRMED");
                }
                Map<String, Object> candidate = pendingSource(product, candidates, data.get("batches"));
                pending.merge(candidate.get("batchKey").toString(), amount(product, "unEntryCount"), BigDecimal::add);
                Map<String, Object> source = new LinkedHashMap<>(candidate);
                source.put("productId", id(product, "id"));
                productFacts.add(source);
            }
        }
        BigDecimal total = received.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(pending.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        if (quantity(sku).signum() <= 0 || total.compareTo(quantity(sku)) != 0) {
            throw new IllegalStateException("SALE_RETURN_MIXED_QUANTITY_UNPROVEN");
        }
        return desired(target, sku, data, candidates, received, pending);
    }

    private List<Map<String, Object>> desired(Map<String, Object> target, Map<String, Object> sku,
                                              Map<String, List<Map<String, Object>>> data, List<Map<String, Object>> candidates,
                                              Map<String, BigDecimal> received, Map<String, BigDecimal> pending) {
        Map<String, BigDecimal> saved = new LinkedHashMap<>();
        for (Map<String, Object> old : rows(data.get("batches"), "skuRowId", id(sku, "id"))) {
            Map<String, Object> candidate = unique(candidates, old);
            String key = candidate.get("batchKey").toString();
            if (quantity(old).signum() <= 0 || saved.putIfAbsent(key, quantity(old)) != null) {
                throw new IllegalStateException("SALE_RETURN_SAVED_BATCH_SOURCE_AMBIGUOUS");
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> candidate : candidates) {
            String key = candidate.get("batchKey").toString();
            BigDecimal ownReceived = received.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal selected = ownReceived.add(pending.getOrDefault(key, BigDecimal.ZERO));
            BigDecimal shipped = amount(candidate, "netActualShipmentQuantity");
            BigDecimal returned = amount(candidate, "wmsReturnedQuantity");
            if (ownReceived.compareTo(returned) > 0 || returned.compareTo(shipped) > 0 || returned.signum() < 0
                    || quantity(candidate).compareTo(shipped.subtract(returned)) != 0) {
                throw new IllegalStateException("SALE_RETURN_MIXED_QUANTITY_UNPROVEN");
            }
            if (saved.getOrDefault(key, BigDecimal.ZERO).compareTo(selected) > 0) {
                throw new IllegalStateException("SALE_RETURN_EXISTING_QUANTITY_EXCEEDS_DEMAND");
            }
            List<Map<String, Object>> claims = data.get("claims").stream()
                    .filter(row -> returnPlanner.sameBatch(row, candidate)).toList();
            if (claims.stream().anyMatch(row -> quantity(row).signum() < 0)) {
                throw new IllegalStateException("SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
            }
            // 保守扣除他单全部选择：无法证明与WMS已收的重叠时不冒险少扣，也不误报真实超退。
            BigDecimal capacity = quantity(candidate).add(ownReceived).subtract(sum(claims));
            if (selected.compareTo(capacity) > 0) {
                throw new IllegalStateException(claims.isEmpty() ? "SALE_RETURN_RETURNABLE_QUANTITY_INSUFFICIENT"
                        : "SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN");
            }
            if (selected.signum() > 0) {
                result.add(returnPlanner.batch(target, sku, candidate, selected));
            }
        }
        return result;
    }

    private Map<String, Object> pendingSource(Map<String, Object> product, List<Map<String, Object>> candidates,
                                              List<Map<String, Object>> saved) {
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        List<Map<String, Object>> anchors = rows(saved, "id", id(product, "sourceBatchId"));
        return unique(candidates, anchors.size() == 1 ? anchors.get(0) : product);
    }

    private Map<String, Object> unique(List<Map<String, Object>> candidates, Map<String, Object> source) {
        List<Map<String, Object>> matches = candidates.stream().filter(row -> returnPlanner.sameBatch(row, source)).toList();
        if (matches.size() != 1) {
            throw new IllegalStateException("SALE_RETURN_SAVED_BATCH_SOURCE_AMBIGUOUS");
        }
        return matches.get(0);
    }

    private boolean provedOutbound(Map<String, Object> fact, Map<String, Object> candidate) {
        if (!Boolean.TRUE.equals(fact.get("originalOutboundComplete"))
                || !(fact.get("originalOutboundIds") instanceof List<?> originals) || originals.isEmpty()
                || !(candidate.get("outboundInventoryDetailIds") instanceof List<?> outbounds)) {
            return false;
        }
        List<String> ids = outbounds.stream().map(Object::toString).toList();
        return originals.stream().allMatch(value -> value != null && ids.contains(value.toString()));
    }

    private BigDecimal sum(List<Map<String, Object>> values) {
        return values.stream().map(DocumentRepairData::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal amount(Map<String, Object> row, String key) {
        if (row.get(key) == null) {
            throw new IllegalStateException("SALE_RETURN_MIXED_QUANTITY_UNPROVEN");
        }
        return new BigDecimal(row.get(key).toString());
    }
}
