package com.huake.erp.wms.migration.model;

import lombok.Getter;

import java.util.List;
import java.util.Map;

/**
 * 整单阻塞时携带独立检查结果，不携带任何可以误执行的部分写计划。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
public class DocumentRepairDiagnosticException extends IllegalStateException {
    /**
     * 每项包含原因、来源行、字段、现值、证据值及处理建议。
     */
    private final List<Map<String, Object>> issues;

    /**
     * 使用首项原因保持既有错误码，并保留全部独立诊断。
     *
     * @param issues 非空诊断
     */
    public DocumentRepairDiagnosticException(List<Map<String, Object>> issues) {
        super(issues.get(0).get("code").toString());
        this.issues = List.copyOf(issues);
    }
}
