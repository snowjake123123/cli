package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 生产、委外退料按原实际出库明细拆分所需的本地证据。
 *
 * @param billId                 退料入库单 ID
 * @param inboundProductId       退料入库产品行 ID
 * @param sourceMaterialLineId   来源生产或委外物料行 ID
 * @param sourceOutboundBillType 原领料或发料单类型
 * @param sourceOutboundBillId   原领料或发料单 ID
 * @param sourceOutboundLineId   旧实际出库 OBD ID
 * @param sourceInboundLineId    原实际出库消费的旧入库 IBD ID
 * @param pdId                   产品 ID
 * @param skuPdId                SKU ID
 * @param warehouseId            原实际出库仓库 ID
 * @param positionId             原实际出库仓位 ID
 * @param outboundQuantity       原实际出库数量
 * @param outboundAt             原实际出库时间
 * @author kimi0614
 * @since 2026-08-24
 */
public record MaterialReturnSplitEvidence(Long billId, Long inboundProductId,
                                          Long sourceMaterialLineId,
                                          Integer sourceOutboundBillType,
                                          Long sourceOutboundBillId,
                                          Long sourceOutboundLineId,
                                          Long sourceInboundLineId,
                                          Long pdId, Long skuPdId,
                                          Long warehouseId, Long positionId,
                                          BigDecimal outboundQuantity,
                                          LocalDateTime outboundAt) {
}

