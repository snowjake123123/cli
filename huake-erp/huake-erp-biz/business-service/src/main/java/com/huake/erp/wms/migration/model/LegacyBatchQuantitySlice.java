package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;

/**
 * 一个旧入库或实际出库中归属于某历史系统批次的数量片。
 *
 * @param legacySystemBatchId ERP 历史系统批次 ID
 * @param quantity            归属数量
 * @author kimi0614
 * @since 2026-08-31
 */
public record LegacyBatchQuantitySlice(Long legacySystemBatchId, BigDecimal quantity) {
}

