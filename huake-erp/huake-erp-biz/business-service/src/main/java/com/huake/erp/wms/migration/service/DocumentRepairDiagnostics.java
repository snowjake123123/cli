package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.model.DocumentRepairDiagnosticException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单据纯计算诊断的六字段格式和受控异常边界。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
final class DocumentRepairDiagnostics {
    private static final Set<String> DOMAIN_CODES = Set.of(
            "SALE_RETURN_SNAPSHOT_SCOPE_REPAIR_UNPROVEN",
            "SALE_RETURN_MIXED_EXECUTION_UNCONFIRMED",
            "SALE_RETURN_PENDING_EXECUTION_UNCONFIRMED",
            "SALE_RETURN_ALIAS_REQUEST_COVERAGE_UNPROVEN",
            "SALE_RETURN_ALIAS_REQUEST_HISTORY_UNPROVEN",
            "SALE_RETURN_ALIAS_RECEIPT_HISTORY_UNPROVEN",
            "SALE_RETURN_MIXED_QUANTITY_UNPROVEN",
            "SALE_RETURN_MIXED_ORIGINAL_OUTBOUND_UNPROVEN",
            "SALE_RETURN_OTHER_CLAIM_COVERAGE_UNPROVEN",
            "SALE_RETURN_UNMATCHED_RECEIPT_PRODUCT",
            "SALE_RETURN_BATCH_QUANTITY_OR_KEY_CONFLICT",
            "SALE_RETURN_BATCH_UNIQUE_KEY_CONFLICT",
            "SALE_RETURN_DUPLICATE_CANDIDATE_KEY",
            "SALE_RETURN_ENTRY_PRODUCT_MISSING",
            "SALE_RETURN_EXISTING_BATCH_AMBIGUOUS",
            "SALE_RETURN_EXISTING_QUANTITY_EXCEEDS_DEMAND",
            "SALE_RETURN_OUTBOUND_SCOPE_MISSING_OR_AMBIGUOUS",
            "SALE_RETURN_PRODUCT_IDENTITY_MISSING",
            "SALE_RETURN_SNAPSHOT_SCOPE_CONFLICT",
            "SALE_RETURN_SKU_SNAPSHOT_MISSING",
            "SALE_RETURN_SPU_SNAPSHOT_MISSING",
            "SALE_RETURN_MIXED_PENDING_DEMAND_UNPROVEN",
            "SALE_RETURN_RECEIPT_ACTION_INVALID",
            "SALE_RETURN_RECEIPT_BATCH_AMBIGUOUS",
            "SALE_RETURN_RECEIPT_BATCH_IDENTITY_CONFLICT",
            "SALE_RETURN_RECEIPT_IDENTITY_CONFLICT",
            "SALE_RETURN_RECEIPT_IDENTITY_INVALID",
            "SALE_RETURN_RECEIPT_NEGATIVE_NET",
            "SALE_RETURN_RECEIPT_SOURCE_MISSING",
            "SALE_RETURN_RETURNABLE_QUANTITY_INSUFFICIENT",
            "SALE_RETURN_SAVED_BATCH_SOURCE_AMBIGUOUS",
            "SALE_RETURN_SKU_SOURCE_AMBIGUOUS",
            "SALE_RETURN_SKU_SOURCE_MISSING",
            "SALE_RETURN_SOURCE_BATCH_ANCHOR_AMBIGUOUS",
            "SALE_RETURN_SOURCE_BATCH_MISSING",
            "SALE_RETURN_SOURCE_INCOMPLETE",
            "SALE_RETURN_UNATTRIBUTED_EXISTING_BATCH",
            "TRANSFER_ALLOCATION_DIMENSION_CONFLICT",
            "TRANSFER_ALLOCATION_SOURCE_MISSING",
            "TRANSFER_ALLOCATION_ZERO_NET",
            "TRANSFER_DETAIL_MISSING",
            "TRANSFER_DOWNSTREAM_EXECUTING_OR_CONSUMED",
            "TRANSFER_DUPLICATE_BATCH_SPLIT",
            "TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT",
            "TRANSFER_EXTRA_SPLIT_ROWS_REQUIRE_REFERENCE_REVIEW",
            "TRANSFER_LINE_KEY_MISSING",
            "TRANSFER_MULTIPLE_ORIGINAL_ALLOCATION_ANCHORS",
            "TRANSFER_QUANTITY_CONSERVATION_FAILED",
            "TRANSFER_SPLIT_LINE_KEY_CONSTRAINT",
            "TRANSFER_STABLE_LINE_IDENTITY_CONFLICT",
            "TRANSFER_UNATTRIBUTED_SPLIT_ROWS",
            "TRANSFER_UNMATCHED_ALLOCATION_ANCHOR");

    private DocumentRepairDiagnostics() {
    }

    /**
     * 仅已定义领域失败允许继续独立检查；程序异常和远程未知原样上抛。
     */
    static void capture(List<Map<String, Object>> issues, IllegalStateException error,
                        Map<String, Object> row, String field, Object source) {
        if (error instanceof DocumentRepairDiagnosticException diagnostic) {
            issues.addAll(diagnostic.getIssues());
        } else if (error.getMessage() != null && DOMAIN_CODES.contains(error.getMessage())) {
            issues.add(issue(error.getMessage(), row, field, row, source,
                    "依据完整来源核对该行；歧义或缺失证据补齐前阻塞整单，不执行部分写入。"));
        } else {
            throw error;
        }
    }

    /**
     * 显式说明依赖检查未运行，不能当成已通过。
     */
    static void dependent(List<Map<String, Object>> issues, Map<String, Object> row, String field) {
        issues.add(issue("DEPENDENT_CHECK_NOT_RUN", row, field, null, null,
                "前置来源或批次校验未通过，修复前置问题后重新预检该依赖阶段。"));
    }

    /**
     * 创建可序列化的完整诊断，缺少实际证据时保留空值。
     */
    static Map<String, Object> issue(String code, Map<String, Object> row, String field,
                                     Object target, Object source, String suggestion) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", code);
        Object sourceId = row.get("id");
        if (sourceId == null) {
            sourceId = row.getOrDefault("reservationBillLineId", row.getOrDefault("anchorId", row.get("productId")));
        }
        result.put("sourceId", sourceId);
        result.put("field", field);
        result.put("targetValue", target);
        result.put("sourceValue", source);
        result.put("suggestion", suggestion);
        return result;
    }

    /**
     * 同一事实可有多个独立错误，追加时不能覆盖先前诊断。
     */
    @SuppressWarnings("unchecked")
    static void addSourceProblem(Map<String, Object> row, Map<String, Object> problem) {
        List<Map<String, Object>> problems = (List<Map<String, Object>>) row.computeIfAbsent(
                "sourceIssues", ignored -> new ArrayList<>());
        problems.add(problem);
    }

    /**
     * 来源层已逐事实采集的阻塞，必须先检查，禁止使用其余事实形成不完整修复。
     */
    @SuppressWarnings("unchecked")
    static void requireValidSources(List<Map<String, Object>> sources) {
        List<Map<String, Object>> issues = new ArrayList<>();
        for (Map<String, Object> source : sources) {
            if (source.get("sourceIssues") instanceof List<?> problems) {
                issues.addAll((List<Map<String, Object>>) problems);
            }
        }
        requireClean(issues);
    }

    /**
     * 有阻塞时整单抛出诊断，调用方不会接收到部分写集合。
     */
    static void requireClean(List<Map<String, Object>> issues) {
        if (!issues.isEmpty()) {
            throw new DocumentRepairDiagnosticException(new ArrayList<>(issues));
        }
    }
}
