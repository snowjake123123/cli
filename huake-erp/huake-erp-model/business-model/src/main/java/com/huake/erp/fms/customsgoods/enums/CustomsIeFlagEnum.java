package com.huake.erp.fms.customsgoods.enums;

import lombok.Getter;

/**
 * 货物报关单进出口标志。
 */
@Getter
public enum CustomsIeFlagEnum {

    /**
     * 出口，本模块仅导入出口（E）数据。
     */
    EXPORT("E", "出口"),

    /**
     * 进口，导入时非出口行跳过并警示。
     */
    IMPORT("I", "进口");

    private final String value;

    private final String desc;

    CustomsIeFlagEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static CustomsIeFlagEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        for (CustomsIeFlagEnum e : values()) {
            if (e.value.equals(value)) {
                return e;
            }
        }
        return null;
    }
}
