package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 旧实际出库消费原入库批次的顺序事实。
 *
 * @param sourceInboundLineId  原入库 IBD ID
 * @param sourceOutboundLineId 实际出库 OBD ID
 * @param outboundQuantity     实际出库数量
 * @param outboundAt           实际出库时间
 * @author kimi0614
 * @since 2026-08-31
 */
public record LegacyOutboundBatchSource(Long sourceInboundLineId,
                                        Long sourceOutboundLineId,
                                        BigDecimal outboundQuantity,
                                        LocalDateTime outboundAt) {
}

