package com.huake.erp.fms.enums;

import lombok.Getter;

/**
 * 货物报关单 - 征减免税方式枚举
 * @author jiangzc
 * @since 2026-11-11
 */
@Getter
public enum FmsTaxRefundLevyReliefTypeEnum {

    /**
     * 1 照章征税
     */
    NORMAL_TAX("1", "照章征税"),
    /**
     * 2 折半征税
     */
    HALF_TAX("2", "折半征税"),
    /**
     * 3 全免
     */
    FULL_EXEMPT("3", "全免"),
    /**
     * 4 特案
     */
    SPECIAL_CASE("4", "特案"),
    /**
     * 5 随征免性质
     */
    FOLLOW_RELIEF("5", "随征免性质"),
    /**
     * 6 保证金
     */
    DEPOSIT("6", "保证金"),
    /**
     * 7 保函
     */
    GUARANTEE_LETTER("7", "保函"),
    /**
     * 8 折半补税
     */
    HALF_SUPPLEMENT_TAX("8", "折半补税"),
    /**
     * 9 全额退税
     */
    FULL_REFUND("9", "全额退税"),
    /**
     * A 不计征关税、增值税和消费税
     */
    NO_CUSTOMS_VAT_CONSUMPTION("A", "不计征关税、增值税和消费税"),
    /**
     * B 不计征关税
     */
    NO_CUSTOMS("B", "不计征关税"),
    /**
     * C 不计征关税、增值税
     */
    NO_CUSTOMS_VAT("C", "不计征关税、增值税"),
    /**
     * D 不计征增值税和消费税
     */
    NO_VAT_CONSUMPTION("D", "不计征增值税和消费税"),
    /**
     * E 不计征增值税
     */
    NO_VAT("E", "不计征增值税");

    /**
     * 征减免税方式代码
     */
    private final String code;
    /**
     * 征减免税方式名称
     */
    private final String name;

    FmsTaxRefundLevyReliefTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    /**
     * 根据code获取枚举
     */
    public static FmsTaxRefundLevyReliefTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (FmsTaxRefundLevyReliefTypeEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
