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
import static com.huake.erp.wms.migration.model.DocumentRepairData.same;

/**
 * 调拨以原预留行定位分配，复用原行和 line_key 并对旧拆行做净量核验。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
public class DocumentTransferRepairPlanner {
    private static final List<String> DIMENSIONS = List.of("pdId", "skuPdId", "warehouseId", "positionId",
            "systemBatchNo", "systemBatchType", "externalBatchNo");
    private static final List<String> FIELDS = List.of("lineKey", "pdId", "skuPdId", "warehouseId", "positionId",
            "systemBatchNo", "systemBatchType", "externalBatchNo", "quantity");

    /**
     * 计算整单调拨修订；存在执行中下游、来源不足或无法唯一归因的旧拆行时阻塞。
     *
     * @param target   调拨出库单
     * @param data     全部明细、下游状态及草稿快照
     * @param evidence 实际分配事实，包含已完成分配
     * @return 完整计划
     */
    public DocumentRepairPlan plan(Map<String, Object> target, Map<String, List<Map<String, Object>>> data,
                                   List<Map<String, Object>> evidence) {
        DocumentRepairPlan plan = new DocumentRepairPlan();
        List<Map<String, Object>> allocations = evidence.stream().filter(row -> row.get("evidenceKind") == null).toList();
        List<Map<String, Object>> details = data.get("details");
        List<Map<String, Object>> issues = new ArrayList<>();
        if (details.isEmpty()) {
            throw new IllegalStateException("TRANSFER_DETAIL_MISSING");
        }
        // 1. 锚点和空业务键分别记录，继续处理身份独立的其他业务行。
        List<Long> detailIds = details.stream().map(row -> id(row, "id")).toList();
        for (Map<String, Object> source : allocations) {
            if (!detailIds.contains(id(source, "anchorId"))) {
                DocumentRepairDiagnostics.capture(issues, new IllegalStateException("TRANSFER_UNMATCHED_ALLOCATION_ANCHOR"),
                        source, "anchorId", source.get("anchorId"));
                try {
                    DocumentRepairDiagnostics.requireValidSources(List.of(source));
                } catch (IllegalStateException error) {
                    DocumentRepairDiagnostics.capture(issues, error, source, "allocationSource", source);
                }
                DocumentRepairDiagnostics.dependent(issues, source, "unmatchedAllocationReconciliation");
            }
        }
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> detail : details) {
            Object key = detail.get("lineKey");
            if (key == null || key.toString().isBlank()) {
                DocumentRepairDiagnostics.capture(issues, new IllegalStateException("TRANSFER_LINE_KEY_MISSING"),
                        detail, "lineKey", null);
                DocumentRepairDiagnostics.dependent(issues, detail, "allocationAndBatchReconciliation");
            } else {
                groups.computeIfAbsent(key.toString(), ignored -> new ArrayList<>()).add(detail);
            }
        }
        for (List<Map<String, Object>> group : groups.values()) {
            List<Long> ids = group.stream().map(row -> id(row, "id")).toList();
            List<Map<String, Object>> sources = allocations.stream().filter(row -> ids.contains(id(row, "anchorId"))).toList();
            try {
                planGroup(plan, group, sources);
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, group.get(0), "allocationAndBatch", sources);
                DocumentRepairDiagnostics.dependent(issues, group.get(0), "groupQuantityPostcheck");
            }
        }
        // 2. 下游状态独立核对；任一失败都阻塞整单并丢弃所有部分更新和草稿清理计划。
        boolean missingInbound = data.getOrDefault("inboundDetails", List.of()).stream()
                .anyMatch(row -> row.get("systemBatchNo") == null || row.get("systemBatchNo").toString().isBlank());
        if (!plan.getTransferUpdates().isEmpty() || !plan.getTransferInserts().isEmpty() || !issues.isEmpty() || missingInbound) {
            boolean completed = data.get("downstream").stream().anyMatch(row -> Objects.equals(id(row, "billStatus"), 3L));
            if (completed && issues.isEmpty()) {
                DocumentTransferCompletedRepair.plan(target, data, evidence, plan);
                return plan;
            }
            for (Map<String, Object> downstream : data.get("downstream")) {
                if (List.of(2L, 3L).contains(id(downstream, "billStatus"))) {
                    DocumentRepairDiagnostics.capture(issues,
                            new IllegalStateException("TRANSFER_DOWNSTREAM_EXECUTING_OR_CONSUMED"),
                            downstream, "billStatus", downstream.get("billStatus"));
                }
            }
            DocumentRepairDiagnostics.requireClean(issues);
            plan.getDrafts().addAll(data.get("drafts"));
        }
        DocumentRepairDiagnostics.requireClean(issues);
        return plan;
    }

    private void planGroup(DocumentRepairPlan plan, List<Map<String, Object>> group, List<Map<String, Object>> sources) {
        if (sources.isEmpty()) {
            throw new IllegalStateException("TRANSFER_ALLOCATION_SOURCE_MISSING");
        }
        List<Long> anchors = sources.stream().map(row -> id(row, "anchorId")).distinct().toList();
        if (anchors.size() != 1) {
            throw new IllegalStateException("TRANSFER_MULTIPLE_ORIGINAL_ALLOCATION_ANCHORS");
        }
        Map<String, Object> original = group.stream().filter(row -> Objects.equals(id(row, "id"), anchors.get(0)))
                .findFirst().orElseThrow();
        if (group.stream().anyMatch(row -> !same(row, original, List.of("pdId", "skuPdId")))) {
            throw new IllegalStateException("TRANSFER_STABLE_LINE_IDENTITY_CONFLICT");
        }
        List<Map<String, Object>> desired = aggregate(sources, original);
        if (desired.size() < group.size()) {
            // 删除旧克隆会影响已消费引用，未确认引用前整组阻塞。
            throw new IllegalStateException("TRANSFER_EXTRA_SPLIT_ROWS_REQUIRE_REFERENCE_REVIEW");
        }
        if (desired.size() > group.size()) {
            throw new IllegalStateException("TRANSFER_SPLIT_LINE_KEY_CONSTRAINT");
        }
        reconcile(plan, group, desired, original);
    }

    private List<Map<String, Object>> aggregate(List<Map<String, Object>> sources, Map<String, Object> original) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> source : sources) {
            try {
                validateAllocation(source, original);
            } catch (IllegalStateException error) {
                DocumentRepairDiagnostics.capture(issues, error, source, "allocationIdentity", source);
                continue;
            }
            if (quantity(source).signum() == 0) {
                continue;
            }
            Map<String, Object> grouped = result.stream().filter(row -> sameDimensions(row, source))
                    .findFirst().orElse(null);
            if (grouped == null) {
                Map<String, Object> next = new LinkedHashMap<>(original);
                next.remove("id");
                next.putAll(DocumentRepairData.project(source, DIMENSIONS));
                if (blank(original.get("externalBatchNo")) && blank(source.get("externalBatchNo"))) {
                    // 已正确的历史空外批不因接口空串与存量NULL差异被当成换批，不触发完成单重建。
                    next.put("externalBatchNo", original.get("externalBatchNo"));
                }
                next.put("quantity", quantity(source));
                result.add(next);
            } else {
                grouped.put("quantity", quantity(grouped).add(quantity(source)));
            }
        }
        DocumentRepairDiagnostics.requireClean(issues);
        if (result.isEmpty()) {
            throw new IllegalStateException("TRANSFER_ALLOCATION_ZERO_NET");
        }
        return result;
    }

    private void validateAllocation(Map<String, Object> source, Map<String, Object> original) {
        List<Map<String, Object>> issues = new ArrayList<>();
        try {
            DocumentRepairDiagnostics.requireValidSources(List.of(source));
        } catch (IllegalStateException error) {
            DocumentRepairDiagnostics.capture(issues, error, source, "sourceIdentity", source);
        }
        for (String field : List.of("pdId", "skuPdId")) {
            if (!same(source, original, List.of(field))) {
                issues.add(DocumentRepairDiagnostics.issue("TRANSFER_ALLOCATION_DIMENSION_CONFLICT", source,
                        field, original.get(field), source.get(field), "分配与原业务行产品身份冲突，核对真实来源。"));
            }
        }
        for (String field : List.of("systemBatchType", "systemBatchNo", "warehouseId", "positionId")) {
            if (source.get(field) == null) {
                issues.add(DocumentRepairDiagnostics.issue("TRANSFER_ALLOCATION_DIMENSION_CONFLICT", source,
                        field, original.get(field), null, "来源缺少完整仓位批次身份，补齐证据前禁止部分计算。"));
            }
        }
        if (quantity(source).signum() < 0) {
            issues.add(DocumentRepairDiagnostics.issue("TRANSFER_ALLOCATION_DIMENSION_CONFLICT", source,
                    "quantity", original.get("quantity"), source.get("quantity"), "核对实际有效分配量，负数量不能作为重建来源。"));
        }
        DocumentRepairDiagnostics.requireClean(issues);
    }

    private void reconcile(DocumentRepairPlan plan, List<Map<String, Object>> saved,
                           List<Map<String, Object>> desired, Map<String, Object> original) {
        List<Map<String, Object>> unused = new ArrayList<>(saved);
        List<Map<String, Object>> missing = new ArrayList<>();
        // 先保留所有已正确的批次，不能让一个错误原行抢占后面的正确克隆。
        for (Map<String, Object> wanted : desired) {
            List<Map<String, Object>> matches = unused.stream().filter(old -> sameDimensions(old, wanted)).toList();
            if (matches.size() > 1) {
                throw new IllegalStateException("TRANSFER_DUPLICATE_BATCH_SPLIT");
            }
            if (matches.isEmpty()) {
                missing.add(wanted);
                continue;
            }
            Map<String, Object> old = matches.get(0);
            if (blank(old.get("externalBatchNo")) && blank(wanted.get("externalBatchNo"))) {
                wanted.put("externalBatchNo", old.get("externalBatchNo"));
            }
            unused.remove(old);
            wanted.put("id", id(old, "id"));
            if (!same(old, wanted, FIELDS)) {
                plan.getTransferUpdates().add(new DocumentRepairChange(old, wanted));
            }
        }
        for (Map<String, Object> wanted : missing) {
            if (unused.isEmpty()) {
                plan.getTransferInserts().add(wanted);
            } else {
                // 原行优先就地更新，所有既有行主键和 line_key 始终保留。
                Map<String, Object> old = unused.contains(original) ? original : unused.get(0);
                unused.remove(old);
                wanted.put("id", id(old, "id"));
                plan.getTransferUpdates().add(new DocumentRepairChange(old, wanted));
            }
        }
        if (!unused.isEmpty()) {
            throw new IllegalStateException("TRANSFER_UNATTRIBUTED_SPLIT_ROWS");
        }
        BigDecimal expected = desired.stream().map(DocumentRepairData::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (expected.signum() <= 0) {
            throw new IllegalStateException("TRANSFER_QUANTITY_CONSERVATION_FAILED");
        }
    }

    private boolean sameDimensions(Map<String, Object> first, Map<String, Object> second) {
        return same(first, second, DIMENSIONS.stream().filter(field -> !field.equals("externalBatchNo")).toList())
                && (Objects.equals(first.get("externalBatchNo"), second.get("externalBatchNo"))
                || blank(first.get("externalBatchNo")) && blank(second.get("externalBatchNo")));
    }

    private boolean blank(Object value) {
        return value == null || value instanceof String text && text.isBlank();
    }
}
