package com.huake.erp.wms.migration.model;

import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ERP 历史迁移单个来源阶段的只读预演结果。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
public class MigrationSourceDryRunResult {

    /**
     * 阶段发现的问题。
     */
    private final List<MigrationDryRunIssue> issues = new ArrayList<>();

    /**
     * 阶段候选数量。
     */
    private final Map<String, Long> candidateCounts = new LinkedHashMap<>();

    /**
     * 各阻断编码对应的来源主键摘要，限制为前 500 条，避免预演响应过大。
     */
    private final Map<String, List<String>> issueRecordIds = new LinkedHashMap<>();

    /**
     * 追加问题来源主键。
     */
    public void addIssueRecordId(String issueCode, Object sourceId) {
        if (issueCode == null || sourceId == null) {
            return;
        }
        List<String> ids = issueRecordIds.computeIfAbsent(issueCode, key -> new ArrayList<>());
        if (ids.size() < 500 && !ids.contains(String.valueOf(sourceId))) {
            ids.add(String.valueOf(sourceId));
        }
    }

    /**
     * 合并一个阶段预演结果。
     *
     * @param other 待合并结果
     */
    public void merge(MigrationSourceDryRunResult other) {
        if (other == null) {
            return;
        }
        issues.addAll(other.getIssues());
        candidateCounts.putAll(other.getCandidateCounts());
        other.getIssueRecordIds().forEach((issueCode, ids) -> ids.forEach(id -> addIssueRecordId(issueCode, id)));
    }
}

