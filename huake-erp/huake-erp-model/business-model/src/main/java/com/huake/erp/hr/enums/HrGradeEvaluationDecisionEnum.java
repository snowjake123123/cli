package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 评估决策枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeEvaluationDecisionEnum {

    PROMOTE(1, "建议晋升"),
    MAINTAIN(2, "维持原级"),
    DEMOTE(3, "建议降级");

    private final Integer val;
    private final String desc;

    HrGradeEvaluationDecisionEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
