package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 销售退货按原出库明细拆分所需的本地证据。
 *
 * @param billId                 销售退货单 ID
 * @param inboundProductId       销售退货入库产品行 ID
 * @param billProductSkuId       退货产品 SKU 行 ID
 * @param returnableBatchKey     原可退批次键
 * @param sourceOutboundBillType 原出库单据类型
 * @param sourceOutboundBillId   原出库单据 ID
 * @param sourceOutboundLineId   原出库产品行 ID
 * @param sourceInboundLineId    原出库实际消费的旧入库 IBD ID
 * @param pdId                   产品 ID
 * @param skuPdId                SKU ID
 * @param outboundQuantity       原实际出库数量
 * @param outboundAt             原实际出库时间
 * @param tenantId               来源租户 ID
 * @param orgId                  来源组织 ID
 * @param saleType               原销售主体类型
 * @param saleId                 原销售主体 ID
 * @author kimi0614
 * @since 2026-08-21
 */
public record SaleReturnSplitEvidence(Long billId, Long inboundProductId,
                                      Long billProductSkuId,
                                      String returnableBatchKey,
                                      Integer sourceOutboundBillType,
                                      Long sourceOutboundBillId,
                                      Long sourceOutboundLineId,
                                      Long sourceInboundLineId,
                                      Long pdId, Long skuPdId,
                                      BigDecimal outboundQuantity,
                                      LocalDateTime outboundAt,
                                      Long tenantId, Long orgId,
                                      Integer saleType, Long saleId) {
}

