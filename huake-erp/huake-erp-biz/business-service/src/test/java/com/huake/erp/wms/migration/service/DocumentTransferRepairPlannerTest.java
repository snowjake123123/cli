package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairDiagnosticException;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 调拨补修的原行身份、旧拆行、错误非空、下游保护与幂等；纯内存计算。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
class DocumentTransferRepairPlannerTest {
    private final DocumentTransferRepairPlanner planner = new DocumentTransferRepairPlanner();

    @Test
    void requiredSplitIsBlockedBeforeViolatingUniqueStableLineKey() {
        Map<String, Object> original = detail(11L, "OLD", "5");
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> planner.plan(target(),
                data(List.of(original)), List.of(source("A", "3"), source("B", "2"))));
        assertEquals("TRANSFER_SPLIT_LINE_KEY_CONSTRAINT", error.getMessage());
    }

    @Test
    void correctOldSplitRowsAreSkippedAndDoNotClearDrafts() {
        var data = data(List.of(detail(11L, "A", "3"), detail(12L, "B", "2")));
        data.put("drafts", List.of(Map.of("id", 100L)));
        DocumentRepairPlan plan = planner.plan(target(), data, List.of(source("A", "3"), source("B", "2")));
        assertTrue(plan.getTransferUpdates().isEmpty());
        assertTrue(plan.getTransferInserts().isEmpty());
        assertTrue(plan.getDrafts().isEmpty());
    }

    @Test
    void wrongNonemptyBatchGetsCorrectedWithoutReplacingOriginalIdentity() {
        DocumentRepairPlan plan = planner.plan(target(), data(List.of(detail(11L, "WRONG", "5"))), List.of(source("A", "5")));
        assertEquals("A", plan.getTransferUpdates().get(0).after().get("systemBatchNo"));
        assertEquals(11L, plan.getTransferUpdates().get(0).after().get("id"));
    }

    @Test
    void executingDownstreamBlocksChanges() {
        var data = data(List.of(detail(11L, "WRONG", "5")));
        data.put("downstream", List.of(Map.of("billStatus", 2)));
        assertThrows(IllegalStateException.class, () -> planner.plan(target(), data, List.of(source("A", "5"))));
    }

    @Test
    void completedDownstreamBlocksRewritingConsumedSourceIdentity() {
        var data = data(List.of(detail(11L, "WRONG", "5")));
        data.put("downstream", List.of(Map.of("billStatus", 3)));
        assertThrows(IllegalStateException.class, () -> planner.plan(target(), data, List.of(source("A", "5"))));
    }

    @Test
    void missingAllocationDoesNotClearDrafts() {
        var data = data(List.of(detail(11L, "WRONG", "5")));
        data.put("drafts", List.of(Map.of("id", 100L)));
        assertThrows(IllegalStateException.class, () -> planner.plan(target(), data, List.of()));
    }

    @Test
    void multipleOriginalAnchorsForOneStableLineAreBlocked() {
        Map<String, Object> second = source("B", "2");
        second.put("anchorId", 12L);
        assertThrows(IllegalStateException.class, () -> planner.plan(target(),
                data(List.of(detail(11L, "A", "3"), detail(12L, "B", "2"))), List.of(source("A", "3"), second)));
    }

    @Test
    void extraOldSplitDoesNotDeleteReferencedRows() {
        assertThrows(IllegalStateException.class, () -> planner.plan(target(),
                data(List.of(detail(11L, "A", "3"), detail(12L, "B", "2"))), List.of(source("A", "5"))));
    }

    @Test
    void missingLineKeyAndMissingOtherAllocationAndConsumedDownstreamAreAllDiagnosed() {
        Map<String, Object> first = detail(11L, "WRONG", "5");
        first.put("lineKey", "");
        Map<String, Object> second = detail(12L, "WRONG", "5");
        second.put("lineKey", "other-line");
        var data = data(List.of(first, second));
        data.put("downstream", List.of(Map.of("id", 88L, "billStatus", 3)));
        var error = assertThrows(DocumentRepairDiagnosticException.class, () -> planner.plan(target(), data, List.of()));
        var codes = error.getIssues().stream().map(issue -> issue.get("code")).toList();
        assertTrue(codes.contains("TRANSFER_LINE_KEY_MISSING"));
        assertTrue(codes.contains("TRANSFER_ALLOCATION_SOURCE_MISSING"));
        assertTrue(codes.contains("TRANSFER_DOWNSTREAM_EXECUTING_OR_CONSUMED"));
        assertTrue(codes.contains("DEPENDENT_CHECK_NOT_RUN"));
    }

    @Test
    void sourceIssueDoesNotHideOtherIndependentLineProblem() {
        Map<String, Object> second = detail(12L, "WRONG", "5");
        second.put("lineKey", "other-line");
        Map<String, Object> source = source("A", "5");
        source.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT",
                Map.of("id", 11L), "pdId", 30L, 999L, "核对真实分配身份")));
        var error = assertThrows(DocumentRepairDiagnosticException.class, () -> planner.plan(target(),
                data(List.of(detail(11L, "WRONG", "5"), second)), List.of(source)));
        assertTrue(error.getIssues().stream().anyMatch(issue -> "TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT".equals(issue.get("code"))));
        assertTrue(error.getIssues().stream().anyMatch(issue -> "TRANSFER_ALLOCATION_SOURCE_MISSING".equals(issue.get("code"))));
    }

    @Test
    void unmatchedAllocationRetainsBothAnchorAndSourceIdentityProblems() {
        Map<String, Object> unmatched = source("A", "5");
        unmatched.put("anchorId", 999L);
        unmatched.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT",
                Map.of("id", 999L), "pdId", 30L, 999L, "核对身份")));
        var error = assertThrows(DocumentRepairDiagnosticException.class, () -> planner.plan(target(),
                data(List.of(detail(11L, "A", "5"))), List.of(source("A", "5"), unmatched)));
        var codes = error.getIssues().stream().map(issue -> issue.get("code")).toList();
        assertTrue(codes.contains("TRANSFER_UNMATCHED_ALLOCATION_ANCHOR"));
        assertTrue(codes.contains("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT"));
    }

    @Test
    void sameLineContinuesEveryAllocationAndReportsEveryInvalidDimension() {
        Map<String, Object> first = source("A", "5");
        first.put("pdId", 999L);
        first.put("skuPdId", 998L);
        Map<String, Object> second = source("B", "-1");
        second.remove("positionId");
        var error = assertThrows(DocumentRepairDiagnosticException.class, () -> planner.plan(target(),
                data(List.of(detail(11L, "WRONG", "5"))), List.of(first, second)));
        assertEquals(List.of("pdId", "skuPdId", "positionId", "quantity"), error.getIssues().stream()
                .filter(issue -> "TRANSFER_ALLOCATION_DIMENSION_CONFLICT".equals(issue.get("code")))
                .map(issue -> issue.get("field")).toList());
    }

    private Map<String, Object> target() {
        return Map.of("id", 1L);
    }

    private Map<String, List<Map<String, Object>>> data(List<Map<String, Object>> details) {
        Map<String, List<Map<String, Object>>> value = new LinkedHashMap<>();
        value.put("details", details);
        value.put("downstream", List.of());
        value.put("drafts", List.of());
        return value;
    }

    private Map<String, Object> detail(Long id, String batch, String amount) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("orderId", 1L);
        row.put("lineKey", "stable-line");
        row.put("pdId", 30L);
        row.put("skuPdId", 40L);
        row.put("warehouseId", 50L);
        row.put("positionId", 60L);
        row.put("systemBatchNo", batch);
        row.put("systemBatchType", 1);
        row.put("externalBatchNo", "EXT-" + batch);
        row.put("quantity", new BigDecimal(amount));
        return row;
    }

    private Map<String, Object> source(String batch, String amount) {
        Map<String, Object> row = detail(99L, batch, amount);
        row.put("anchorId", 11L);
        return row;
    }
}
