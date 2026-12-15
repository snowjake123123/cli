package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 评估委员会成员类型枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeEvaluationMemberTypeEnum {

    RESPONSIBLE(1, "负责人"),
    COMMITTEE(2, "委员");

    private final Integer val;
    private final String desc;

    HrGradeEvaluationMemberTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
