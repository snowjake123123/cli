package com.huake.erp.fms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 库存对账 SKU 仓库类型成本聚合结果。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
public class FmsInventoryCostAggregate {
    private Long skuPdId;
    private Integer warehouseType;
    private BigDecimal openingAmount;
    private BigDecimal inboundAmount;
    private BigDecimal reverseInboundAmount;
    private BigDecimal outboundAmount;
    private BigDecimal reverseOutboundAmount;
    private BigDecimal closingAmount;
    private BigDecimal inboundQty;
    private BigDecimal reverseInboundQty;
    private BigDecimal outboundQty;
    private BigDecimal reverseOutboundQty;
}
