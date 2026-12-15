package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author heyangyang
 * @since 2022-12-22
 */
@Getter
@AllArgsConstructor
public enum CustomerRangeEnum {

    /**
     * 0 全部客户
     * 1 待跟进客户
     * 2 未成交客户
     * 3 已成交客户
     * 4 重点客户
     */
    ALL_CUSTOMER(0, "全部客户"),
    FOLLOWED_UP(1, "待跟进客户"),
    UNCOMPLETED(2, "未成交客户"),
    COMPLETED(3, "已成交客户"),
    IMPORTANT(4, "重点客户");

    private final Integer key;

    private final String values;

}
