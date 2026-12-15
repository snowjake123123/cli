package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;

/**
 * 已按原出库明细核平的销售退货入库拆分片。
 *
 * @param ibdId                  旧入库来源根 ID
 * @param billId                 销售退货入库单 ID
 * @param skuPdId                入库 SKU ID
 * @param inboundProductId       销售退货入库产品行 ID
 * @param billProductSkuId       销售退货产品 SKU 行 ID
 * @param sourceOutboundBillType 原出库单据类型
 * @param sourceOutboundBillId   原出库单据 ID
 * @param sourceOutboundLineId   原出库产品行 ID
 * @param sourceInboundLineId    原出库实际消费的旧入库 IBD ID
 * @param returnableBatchKey     原可退批次键
 * @param returnQuantity         拆分退回数量
 * @param returnSplitKey         稳定拆分键
 * @author kimi0614
 * @since 2026-08-21
 */
public record ReturnInboundSplitClosure(Long ibdId, Long billId, Long skuPdId,
                                        Long inboundProductId,
                                        Long billProductSkuId,
                                        Integer sourceOutboundBillType,
                                        Long sourceOutboundBillId,
                                        Long sourceOutboundLineId,
                                        Long sourceInboundLineId,
                                        String returnableBatchKey,
                                        BigDecimal returnQuantity,
                                        String returnSplitKey) {
}

