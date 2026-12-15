package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * ERP 业务行成本金额输入。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostBusinessAmountLine {

    /** 对应 {@link CostExpectedLine#getLineKey()} 的稳定键。 */
    private String lineKey;

    /** 当前业务行总金额。 */
    private BigDecimal businessAmount;
}
