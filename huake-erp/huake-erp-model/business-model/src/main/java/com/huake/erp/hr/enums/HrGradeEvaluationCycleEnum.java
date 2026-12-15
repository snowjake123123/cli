package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 评估周期枚举
 * 即时评审在设置中由immediateEnabled独立控制，但在申请的evaluationCycle字段中使用IMMEDIATE值
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeEvaluationCycleEnum {

    ANNUAL(1, "年度"),
    SEMI_ANNUAL(2, "半年"),
    QUARTERLY(3, "季度"),
    /** 即时评审（申请evaluationCycle字段使用，设置中由immediateEnabled控制） */
    IMMEDIATE(4, "即时");

    private final Integer val;
    private final String desc;

    HrGradeEvaluationCycleEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 根据val获取枚举，用于switch表达式
     */
    public static HrGradeEvaluationCycleEnum fromVal(Integer val) {
        for (HrGradeEvaluationCycleEnum e : values()) {
            if (e.val.equals(val)) {
                return e;
            }
        }
        throw new IllegalArgumentException("未知的职级设置类型: " + val);
    }
}
