package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 职级层级枚举类
 *
 * @author lwk
 * @since 2026-06-03
 */
@Getter
public enum HrLevelRankEnum {

    BASIC(1, "基层"),
    BACKBONE(2, "骨干"),
    MIDDLE(3, "中层"),
    SENIOR(4, "高层"),
    EXECUTIVE(5, "决策");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrLevelRankEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
    public static String getDescByVal(Integer val) {
        if (val == null) {
            return null;
        }
        for (HrLevelRankEnum e : values()) {
            if (e.getVal().equals(val)) {
                return e.getDesc();
            }
        }
        return null;
    }

}
