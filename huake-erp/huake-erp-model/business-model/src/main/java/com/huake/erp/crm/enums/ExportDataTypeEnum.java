package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author jiangzc
 * @since 2022-12-02
 */
@Getter
@AllArgsConstructor
public enum ExportDataTypeEnum {

    /**
     * 成交客户
     */
    TRANSACTION_STATUS(0, "成交客户"),

    /**
     * 所有客户
     */
    ALL_CUSTOMER_STATUS(1, "所有客户");

    private final Integer value;

    private final String description;

}
