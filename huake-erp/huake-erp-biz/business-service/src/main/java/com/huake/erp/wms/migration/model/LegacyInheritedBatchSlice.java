package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;

/**
 * 继承型旧入库与原实际出库之间的数量拆分片。
 *
 * @param inboundIbdId         继承型入库 IBD ID
 * @param inboundProductLineId 继承型入库产品行 ID
 * @param sourceOutboundLineId 原实际出库 OBD ID
 * @param sourceInboundLineId  原实际出库消费的 IBD ID
 * @param quantity             本拆分片数量
 * @param sourceSubKey         稳定拆分键
 * @author kimi0614
 * @since 2026-08-31
 */
public record LegacyInheritedBatchSlice(Long inboundIbdId,
                                        Long inboundProductLineId,
                                        Long sourceOutboundLineId,
                                        Long sourceInboundLineId,
                                        BigDecimal quantity,
                                        String sourceSubKey) {
}

