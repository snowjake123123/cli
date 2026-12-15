package com.huake.erp.wms.service.inv;

import java.time.LocalDate;

/**
 * WMS 实际入库仓位批次聚合键。
 *
 * @param productId 产品行 ID
 * @param warehouseId 仓库 ID
 * @param positionId 仓位 ID
 * @param systemBatchNo 系统批次号
 * @param systemBatchType 系统批次来源类型
 * @param externalBatchNo 外部批次号
 * @param productionDate 生产日期
 * @param expiryDate 失效日期
 * @author kimi0614
 * @since 2026-08-14
 */
public record WmsActualReceiptPositionKey(Long productId, Long warehouseId, Long positionId, String systemBatchNo,
                                          Integer systemBatchType, String externalBatchNo,
                                          LocalDate productionDate, LocalDate expiryDate) {
}
