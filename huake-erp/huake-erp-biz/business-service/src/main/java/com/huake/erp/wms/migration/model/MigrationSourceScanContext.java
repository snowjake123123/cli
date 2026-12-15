package com.huake.erp.wms.migration.model;

import java.time.LocalDateTime;

/**
 * ERP 历史迁移来源扫描上下文。
 *
 * @param sourceCutoffAt       已停写的来源截止时间
 * @param maxFragmentsPerStage 每阶段最多扫描的分片数，0 表示不限制
 * @author kimi0614
 * @since 2026-08-21
 */
public record MigrationSourceScanContext(LocalDateTime sourceCutoffAt, int maxFragmentsPerStage) {

    /**
     * 创建全量扫描上下文。
     *
     * @param sourceCutoffAt 已停写的来源截止时间
     */
    public MigrationSourceScanContext(LocalDateTime sourceCutoffAt) {
        this(sourceCutoffAt, 0);
    }
}
