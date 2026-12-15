package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * ERP 业务行成本结转结果。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostLineResult {

    /** ERP 业务行稳定键。 */
    private String lineKey;

    /** 产品 ID。 */
    private Long pdId;

    /** SKU 产品 ID。 */
    private Long skuPdId;

    /** 结转数量。 */
    private BigDecimal quantity;

    /** FIFO 成本金额。 */
    private BigDecimal fifoAmount;

    /** MWAM 成本金额。 */
    private BigDecimal mwamAmount;

    /** 参数选中方法对应的展示成本金额。 */
    private BigDecimal selectedAmount;
}
