package com.huake.erp.wms.migration.model;

import java.util.List;

/**
 * 历史系统批次初始化批量写入计划。
 *
 * @param batches 待写入的历史系统批次
 * @param details 待写入的历史批次来源明细
 * @author kimi0614
 * @since 2026-08-26
 */
public record LegacyBatchInitializationPlan(List<LegacySystemBatchWriteRow> batches,
                                            List<LegacyBatchDetailWriteRow> details) {
}

