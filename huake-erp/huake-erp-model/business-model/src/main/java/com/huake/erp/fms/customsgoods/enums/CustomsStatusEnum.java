package com.huake.erp.fms.customsgoods.enums;

import lombok.Getter;

/**
 * 货物报关单报关状态。
 * 仅用于列表静态漏斗展示，取值与库存原文一致，预留扩展。
 */
@Getter
public enum CustomsStatusEnum {

    /**
     * 暂存。
     */
    ZC("暂存"),

    /**
     * 放行。
     */
    FX("放行"),

    /**
     * 结关。
     */
    JG("结关");

    private final String value;

    CustomsStatusEnum(String value) {
        this.value = value;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static CustomsStatusEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        for (CustomsStatusEnum e : values()) {
            if (e.value.equals(value)) {
                return e;
            }
        }
        return null;
    }
}
