package com.huake.erp.wms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 供应退货出库产品成本累计结果。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Getter
@Setter
public class SupplyReturnOutboundProductCost {

    /**
     * 结转数量。
     */
    private BigDecimal quantity = BigDecimal.ZERO;

    /**
     * FIFO 成本金额。
     */
    private BigDecimal fifoAmount = BigDecimal.ZERO;

    /**
     * MWAM 成本金额。
     */
    private BigDecimal mwamAmount = BigDecimal.ZERO;

    /**
     * 参数选中方法的成本金额。
     */
    private BigDecimal selectedAmount = BigDecimal.ZERO;
}
