package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;

/**
 * 继承型旧入库拆分片与历史系统批次的已封存映射。
 *
 * @param inboundIbdId         继承型入库 IBD ID
 * @param sourceSubKey         稳定拆分子键
 * @param inboundProductLineId 入库产品行 ID
 * @param legacySystemBatchId  ERP 历史系统批次 ID
 * @param systemBatchNo        历史系统批次号
 * @param sourceQuantity       拆分数量
 * @author kimi0614
 * @since 2026-08-31
 */
public record LegacyInheritedBatchMapping(Long inboundIbdId,
                                          String sourceSubKey,
                                          Long inboundProductLineId,
                                          Long legacySystemBatchId,
                                          String systemBatchNo,
                                          BigDecimal sourceQuantity) {
}

