package com.huake.erp.fms.customsgoods.enums;

import lombok.Getter;

/**
 * 货物报关单重复数据导入策略。
 */
@Getter
public enum DuplicateStrategyEnum {

    /**
     * 覆盖导入（默认）。
     */
    COVER(1, "覆盖导入"),

    /**
     * 跳过导入。
     */
    SKIP(2, "跳过导入");

    private final int value;

    private final String desc;

    DuplicateStrategyEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static DuplicateStrategyEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (DuplicateStrategyEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
