package com.huake.erp.fms.enums;

import lombok.Getter;

/**
 * @author jiangzc
 * @since 2026-08-28
 */

@Getter
public enum FmsInvoiceBusinessPartnerEnum {

    /** 1 供货商 */
    SUPPLIER(1, "SUPPLIER", "供货商"),
    /** 2 承运商 */
    CARRIER(2, "CARRIER", "承运商"),
    /** 3 收款账户名 */
    PAYEE_ACCOUNT(3, "PAYEE_ACCOUNT", "收款账户名"),
    /** 4 制单人 */
    CREATE_USER(4, "CREATE_USER", "制单人"),
    /** 5 无 */
    NONE(5, "NONE", "无");

    private final int value;
    private final String code;
    private final String desc;

    FmsInvoiceBusinessPartnerEnum(int value, String code, String desc) {
        this.value = value;
        this.code = code;
        this.desc = desc;
    }

    public int getValue() {
        return value;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 根据int值获取枚举
     */
    public static FmsInvoiceBusinessPartnerEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (FmsInvoiceBusinessPartnerEnum item : values()) {
            if (item.getValue() == value) {
                return item;
            }
        }
        return null;
    }
}
