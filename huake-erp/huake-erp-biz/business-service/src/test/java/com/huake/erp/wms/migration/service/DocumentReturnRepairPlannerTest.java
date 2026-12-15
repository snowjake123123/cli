package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairDiagnosticException;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 退货补修的实收、FIFO、半完成、错误非空和正确幂等场景；不连接数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class DocumentReturnRepairPlannerTest {
    private final DocumentReturnRepairPlanner planner = new DocumentReturnRepairPlanner();

    @Test
    void completedBuildsFromReceiptAndUsesSkuRowIdRatherThanSnapshotId() {
        DocumentRepairPlan plan = planner.completed(target(), data(), List.of(receipt()));
        assertEquals(1, plan.getBatchInserts().size());
        assertEquals(11L, plan.getBatchInserts().get(0).get("skuRowId"));
        assertEquals(1, plan.getProductUpdates().size());
        assertEquals("SRB-V2:116:1:30:40:receipt-A", plan.getProductUpdates().get(0).after().get("batchKey"));
    }

    @Test
    void completedCorrectRowsGenerateNoBusinessWrite() {
        Map<String, List<Map<String, Object>>> data = data();
        Map<String, Object> batch = saved("SRB-V2:116:1:30:40:receipt-A", "5");
        data.put("batches", List.of(batch));
        Map<String, Object> product = data.get("products").get(0);
        product.put("sourceBatchId", 91L);
        product.put("batchKey", batch.get("batchKey"));
        product.put("systemBatchNo", "SYS-A");
        product.put("systemBatchType", 1);
        product.put("externalBatchNo", "EXT-A");
        DocumentRepairPlan plan = planner.completed(target(), data, List.of(receipt()));
        assertTrue(plan.getBatchInserts().isEmpty());
        assertTrue(plan.getBatchUpdates().isEmpty());
        assertTrue(plan.getProductUpdates().isEmpty());
    }

    @Test
    void completedExistingBatchWithWrongNonzeroSourceOnlyRepairsReference() {
        Map<String, List<Map<String, Object>>> data = data();
        data.put("batches", List.of(saved("SRB-V2:116:1:30:40:receipt-A", "5")));
        data.get("products").get(0).put("sourceBatchId", 999L);
        DocumentRepairPlan plan = planner.completed(target(), data, List.of(receipt()));
        assertTrue(plan.getBatchInserts().isEmpty());
        assertEquals(91L, plan.getProductUpdates().get(0).after().get("sourceBatchId"));
    }

    @Test
    void completedMissingReceiptBlocksWholeObject() {
        assertThrows(IllegalStateException.class, () -> planner.completed(target(), data(), List.of()));
    }

    @Test
    void completedConflictingProductIdentityBlocks() {
        Map<String, Object> receipt = receipt();
        receipt.put("skuPdId", 999L);
        assertThrows(IllegalStateException.class, () -> planner.completed(target(), data(), List.of(receipt)));
    }

    @Test
    void completedUniqueReceiptCorrectsWrongNonemptyBatchIdentity() {
        Map<String, List<Map<String, Object>>> data = data();
        Map<String, Object> old = saved("foreign-batch", "5");
        old.put("systemBatchNo", "OTHER");
        data.put("batches", List.of(old));
        var plan = planner.completed(target(), data, List.of(receipt()));
        assertEquals(1, plan.getBatchUpdates().size());
        assertEquals("SYS-A", plan.getBatchUpdates().get(0).after().get("systemBatchNo"));
    }

    @Test
    void pendingAllocatesFifoWithoutPartialInsufficientPlan() {
        Map<String, Object> first = candidate("A", "3");
        Map<String, Object> second = candidate("B", "4");
        var fifoData = data();
        fifoData.put("products", List.of());
        DocumentRepairPlan plan = planner.pending(target(), fifoData, List.of(first, second));
        assertEquals(2, plan.getBatchInserts().size());
        assertEquals(new BigDecimal("3"), plan.getBatchInserts().get(0).get("quantity"));
        assertEquals(new BigDecimal("2"), plan.getBatchInserts().get(1).get("quantity"));
        assertThrows(IllegalStateException.class, () -> planner.pending(target(), data(), List.of(first)));
    }

    @Test
    void pendingPartialSavedSelectionOnlyAddsMissingQuantity() {
        Map<String, List<Map<String, Object>>> data = data();
        data.put("batches", List.of(saved("A", "2")));
        DocumentRepairPlan plan = planner.pending(target(), data, List.of(candidate("A", "5")));
        assertTrue(plan.getBatchInserts().isEmpty());
        assertEquals(new BigDecimal("5"), plan.getBatchUpdates().get(0).after().get("quantity"));
        assertEquals(1L, plan.getBatchUpdates().get(0).after().get("version"));
    }

    @Test
    void pendingDuplicateSnapshotSourceIsBlocked() {
        Map<String, List<Map<String, Object>>> data = data();
        Map<String, Object> duplicate = new LinkedHashMap<>(data.get("skus").get(0));
        duplicate.put("id", 12L);
        data.put("skus", List.of(data.get("skus").get(0), duplicate));
        assertThrows(IllegalStateException.class, () -> planner.pending(target(), data, List.of(candidate("A", "20"))));
    }

    @Test
    void pendingExistingSelectionAboveDemandIsBlocked() {
        Map<String, List<Map<String, Object>>> data = data();
        data.put("batches", List.of(saved("A", "6")));
        assertThrows(IllegalStateException.class, () -> planner.pending(target(), data, List.of(candidate("A", "10"))));
    }

    @Test
    void multipleFifoBatchesCannotArbitrarilyReplaceInvalidNonzeroAnchor() {
        var data = data();
        data.get("products").get(0).put("sourceBatchId", 999L);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> planner.pending(target(), data,
                List.of(candidate("A", "3"), candidate("B", "4"))));
        assertEquals("SALE_RETURN_SOURCE_BATCH_ANCHOR_AMBIGUOUS", error.getMessage());
    }

    @Test
    void pendingPreservesSourceProductionAndExpiryDates() {
        Map<String, Object> source = candidate("A", "5");
        source.put("productionDate", "2026-10-01");
        source.put("expiryDate", "2027-10-01");
        var plan = planner.pending(target(), data(), List.of(source));
        assertEquals("2026-10-01", plan.getBatchInserts().get(0).get("productionDate"));
        assertEquals("2027-10-01", plan.getBatchInserts().get(0).get("expiryDate"));
    }

    @Test
    void completedCollectsMissingReceiptsForEveryIndependentProduct() {
        var data = data();
        Map<String, Object> other = new LinkedHashMap<>(data.get("products").get(0));
        other.put("id", 52L);
        data.put("products", List.of(data.get("products").get(0), other));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.completed(target(), data, List.of()));
        var problems = error.getIssues().stream().filter(issue ->
                "SALE_RETURN_RECEIPT_SOURCE_MISSING".equals(issue.get("code"))).toList();
        assertEquals(List.of(51L, 52L), problems.stream().map(issue -> issue.get("sourceId")).toList());
        assertTrue(error.getIssues().stream().anyMatch(issue -> "DEPENDENT_CHECK_NOT_RUN".equals(issue.get("code"))));
        assertTrue(error.getIssues().stream().allMatch(issue -> issue.size() == 6));
    }

    @Test
    void pendingContinuesOtherSkuAfterFirstMissingSourceAndDoesNotReturnPartialPlan() {
        var data = data();
        Map<String, Object> other = new LinkedHashMap<>(data.get("skus").get(0));
        other.put("id", 12L);
        other.put("skuSnapshotId", 23L);
        other.put("skuPdId", 41L);
        data.put("skus", List.of(data.get("skus").get(0), other));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.pending(target(), data, List.of()));
        assertEquals(List.of(11L, 12L), error.getIssues().stream()
                .filter(issue -> "SALE_RETURN_RETURNABLE_QUANTITY_INSUFFICIENT".equals(issue.get("code")))
                .map(issue -> issue.get("sourceId")).toList());
    }

    @Test
    void orphanExistingBatchStillBlocksWholeCompletedDocument() {
        var data = data();
        Map<String, Object> orphan = saved("orphan", "5");
        orphan.put("skuRowId", 999L);
        data.put("batches", List.of(orphan));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.completed(target(), data, List.of(receipt())));
        assertTrue(error.getIssues().stream().anyMatch(issue ->
                "SALE_RETURN_UNATTRIBUTED_EXISTING_BATCH".equals(issue.get("code")) && Long.valueOf(91L).equals(issue.get("sourceId"))));
    }

    @Test
    void sourceDiagnosticsPreventComputingPartialReceiptNet() {
        Map<String, Object> bad = receipt();
        bad.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_IDENTITY_INVALID",
                Map.of("id", 51L), "positionId", null, null, "补齐真实仓位")));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.completed(target(), data(), List.of(receipt(), bad)));
        assertEquals("SALE_RETURN_RECEIPT_IDENTITY_INVALID", error.getMessage());
        assertTrue(error.getIssues().stream().anyMatch(issue -> "DEPENDENT_CHECK_NOT_RUN".equals(issue.get("code"))));
    }

    @Test
    void receiptOutsideProductScopeCannotBeDiscardedEvenWhenAnotherSourceIsValid() {
        Map<String, Object> unmatched = receipt();
        unmatched.remove("productId");
        unmatched.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_ACTION_INVALID",
                Map.of(), "actionType", 9, null, "核对动作")));
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.completed(target(), data(), List.of(receipt(), unmatched)));
        var codes = error.getIssues().stream().map(issue -> issue.get("code")).toList();
        assertTrue(codes.contains("SALE_RETURN_UNMATCHED_RECEIPT_PRODUCT"));
        assertTrue(codes.contains("SALE_RETURN_RECEIPT_ACTION_INVALID"));
    }

    @Test
    void sameProductContinuesEveryReceiptAndReportsEveryIdentityField() {
        Map<String, Object> first = receipt();
        first.put("pdId", 999L);
        first.put("skuPdId", 998L);
        Map<String, Object> second = receipt();
        second.remove("systemBatchNo");
        second.remove("systemBatchType");
        var error = assertThrows(DocumentRepairDiagnosticException.class,
                () -> planner.completed(target(), data(), List.of(first, second)));
        assertEquals(List.of("pdId", "skuPdId", "systemBatchNo", "systemBatchType"), error.getIssues().stream()
                .filter(issue -> "SALE_RETURN_RECEIPT_IDENTITY_CONFLICT".equals(issue.get("code")))
                .map(issue -> issue.get("field")).toList());
    }

    private Map<String, Object> target() {
        return new LinkedHashMap<>(Map.of("id", 1L));
    }

    private Map<String, List<Map<String, Object>>> data() {
        Map<String, List<Map<String, Object>>> value = new LinkedHashMap<>();
        value.put("skus", List.of(new LinkedHashMap<>(Map.of("id", 11L, "skuSnapshotId", 22L,
                "pdId", 30L, "skuPdId", 40L, "quantity", new BigDecimal("5")))));
        value.put("products", List.of(new LinkedHashMap<>(Map.of("id", 51L, "orderId", 61L,
                "skuSnapshotId", 22L, "pdId", 30L, "skuPdId", 40L))));
        value.put("batches", new ArrayList<>());
        value.put("entries", List.of());
        return value;
    }

    private Map<String, Object> receipt() {
        return new LinkedHashMap<>(Map.of("productId", 51L, "pdId", 30L, "skuPdId", 40L,
                "receiptBatchKey", "receipt-A", "systemBatchNo", "SYS-A", "systemBatchType", 1,
                "externalBatchNo", "EXT-A", "quantity", new BigDecimal("5")));
    }

    private Map<String, Object> candidate(String key, String amount) {
        Map<String, Object> row = receipt();
        row.put("batchKey", key);
        row.put("quantity", new BigDecimal(amount));
        return row;
    }

    private Map<String, Object> saved(String key, String amount) {
        Map<String, Object> row = candidate(key, amount);
        row.remove("productId");
        row.remove("receiptBatchKey");
        row.put("id", 91L);
        row.put("skuRowId", 11L);
        row.put("billId", 1L);
        row.put("version", 0L);
        return row;
    }
}
