package com.huake.erp.fms.customsgoods.enums;

import lombok.Getter;

/**
 * 货物报关单导入模式。
 */
@Getter
public enum GoodsImportModeEnum {

    /**
     * 批量导入。
     */
    BATCH(1, "批量导入"),

    /**
     * 单一导入。
     */
    SINGLE(2, "单一导入"),

    /**
     * 原件导入。
     */
    ORIGINAL(3, "原件导入");

    private final int value;

    private final String desc;

    GoodsImportModeEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static GoodsImportModeEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (GoodsImportModeEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
