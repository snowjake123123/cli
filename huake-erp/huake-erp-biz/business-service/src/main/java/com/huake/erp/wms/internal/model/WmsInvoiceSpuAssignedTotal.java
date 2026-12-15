package com.huake.erp.wms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 同源出运计划 SPU 已分派 SKU 订单量汇总。
 *
 * @author heyangyang
 * @since 2026-10-27
 */
@Getter
@Setter
public class WmsInvoiceSpuAssignedTotal {

    /**
     * 产品 SPU ID。
     */
    private Long pdId;

    /**
     * 已分派到 SKU 行的订单量合计：SKU 行按 SKU+精确备货桶去重后取单桶订单量再求和，
     * 拆单复制产生的重复 SKU 行不会重复累计。
     */
    private BigDecimal assignedQty;
}
