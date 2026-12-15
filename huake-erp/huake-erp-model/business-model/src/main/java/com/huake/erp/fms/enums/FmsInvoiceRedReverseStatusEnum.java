package com.huake.erp.fms.enums;

import lombok.Getter;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Getter
public enum FmsInvoiceRedReverseStatusEnum {
    NOT_REVERSE(0, "未红冲"),
    PART_REVERSE(1, "部分红冲"),
    FULL_REVERSE(2, "全部红冲");

    private final Integer code;
    private final String desc;

    FmsInvoiceRedReverseStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据code获取枚举
     */
    public static FmsInvoiceRedReverseStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (FmsInvoiceRedReverseStatusEnum statusEnum : FmsInvoiceRedReverseStatusEnum.values()) {
            if (statusEnum.code.equals(code)) {
                return statusEnum;
            }
        }
        return null;
    }

}
