package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 冲销出库成本结转行上下文，按原出库事实固化期望行，供生产领料、委外发料等冲销链路共用。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class ReverseOutboundCostLineContext {

    /**
     * 成本期望行键，与冲销请求行键一致。
     */
    private String lineKey;

    /**
     * 来源物料行 ID。
     */
    private Long sourceLineId;

    /**
     * 执行出库单产品行 ID。
     */
    private Long executionLineId;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;

    /**
     * 本次冲销数量。
     */
    private BigDecimal reverseQuantity;
}
