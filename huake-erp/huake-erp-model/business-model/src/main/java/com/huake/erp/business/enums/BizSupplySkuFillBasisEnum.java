package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 收款状态
 *
 * @author heyangyang
 * @since 2026-06-11
 */
@Getter
@AllArgsConstructor
public enum BizSupplySkuFillBasisEnum {

    /**
     * 新增
     */
    ADD(0, "新增"),
    /**
     * 复购
     */
    REPEAT(1, "复购"),
    /**
     * 询价
     */
    INQUIRY(2, "询价"),
    /**
     * 售后
     */
    AFTER_SALE(3, "售后");

    private final Integer value;
    private final String desc;
}
