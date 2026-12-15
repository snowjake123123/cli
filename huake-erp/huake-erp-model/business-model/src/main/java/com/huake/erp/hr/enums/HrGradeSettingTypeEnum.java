package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 职级设置类型枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeSettingTypeEnum {

    BASIC(1, "基础设置"),
    RULE(2, "评估周期"),
    SCORE(3, "评委设置"),
    REVIEW(4, "评估参数"),
    APPLICATION_BASIS(5, "申请依据");

    private final Integer val;
    private final String desc;

    HrGradeSettingTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 根据val获取枚举，用于switch表达式
     */
    public static HrGradeSettingTypeEnum fromVal(Integer val) {
        for (HrGradeSettingTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e;
            }
        }
        throw new IllegalArgumentException("未知的职级设置类型: " + val);
    }
}
