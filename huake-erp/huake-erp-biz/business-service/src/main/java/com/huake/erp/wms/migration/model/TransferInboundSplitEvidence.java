package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 调拨入库继承原调拨出库批次的拆分证据。
 *
 * @param inboundIbdId         调拨入库 IBD ID
 * @param inboundProductLineId 调拨入库来源产品行 ID
 * @param sourceOutboundLineId 原调拨出库 OBD ID
 * @param sourceInboundLineId  原调拨出库消费的旧入库 IBD ID
 * @param pdId                 产品 ID
 * @param skuPdId              SKU 产品 ID
 * @param outboundQuantity     原调拨实际出库数量
 * @param outboundAt           原调拨实际出库时间
 * @author kimi0614
 * @since 2026-08-31
 */
public record TransferInboundSplitEvidence(Long inboundIbdId,
                                           Long inboundProductLineId,
                                           Long sourceOutboundLineId,
                                           Long sourceInboundLineId,
                                           Long pdId,
                                           Long skuPdId,
                                           BigDecimal outboundQuantity,
                                           LocalDateTime outboundAt) {
}

