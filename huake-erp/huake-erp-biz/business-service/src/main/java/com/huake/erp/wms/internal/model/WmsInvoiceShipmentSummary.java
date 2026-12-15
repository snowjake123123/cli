package com.huake.erp.wms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 同源出运计划 SKU 计划发货汇总。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class WmsInvoiceShipmentSummary {

    /**
     * 产品 SPU ID。
     */
    private Long pdId;

    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;

    /**
     * 精确备货方式：0 库存、1 采购、2 生产、5 委外。
     */
    private Integer stockUpType;

    /**
     * 直发计划发货数量。
     */
    private BigDecimal directQty;

    /**
     * 非直发计划发货数量。
     */
    private BigDecimal nonDirectQty;

    /**
     * 计划发货总数量，兼容历史未拆分直发和非直发的单据。
     */
    private BigDecimal plannedQty;

    /**
     * 已发标品数量合计（release v5.20.0 标品/赠品拆分口径）。
     */
    private BigDecimal sentNormalQty;

    /**
     * 已发赠品数量合计（release v5.20.0 标品/赠品拆分口径）。
     */
    private BigDecimal sentGiveawayQty;

    /**
     * 已承载数量：执行中已审批单按本单已发（标品+赠品）计，已完成单按实际出库计，历史空出库回退计划口径。
     */
    private BigDecimal carriedQty;

    /**
     * 已承载标品数量：实际出库口径取出库标品列，回退口径按 先标品后赠品 对承载量做列分配。
     */
    private BigDecimal carriedNormalQty;

    /**
     * 已承载赠品数量：与 carriedQty - carriedNormalQty 恒等。
     */
    private BigDecimal carriedGiveawayQty;
}
