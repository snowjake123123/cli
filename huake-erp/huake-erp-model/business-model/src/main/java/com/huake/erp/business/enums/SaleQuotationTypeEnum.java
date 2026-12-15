package com.huake.erp.business.enums;

import lombok.Getter;

/**
 * 报价单类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-21
 */
@Getter
public enum SaleQuotationTypeEnum {

    /**
     * 报价单类型枚举
     */
    EXPORT(1, "出口报价"),
    DOMESTIC(0, "内销报价");

    /**
     * 采购类型
     */
    private final Integer val;
    /**
     * 类型名称
     */
    private final String desc;

    SaleQuotationTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
