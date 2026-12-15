package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.migration.entity.WmsMigrationBatch;

/**
 * ERP 历史迁移准备结果。
 *
 * @param batch  迁移批次
 * @param reused 是否复用已有批次
 * @author kimi0614
 * @since 2026-08-21
 */
public record MigrationPrepareResult(WmsMigrationBatch batch, boolean reused) {
}

