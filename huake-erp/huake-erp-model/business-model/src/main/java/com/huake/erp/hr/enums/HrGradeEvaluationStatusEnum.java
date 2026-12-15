package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 评估状态枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeEvaluationStatusEnum {

    NOT_EVALUATED(0, "未评估"),
    EVALUATING(1, "评估中"),
    PENDING_APPROVAL(2, "审批中"),
    PASSED(3, "已通过"),
    FAILED(4, "未通过"),
    CLOSED(5, "已关闭");

    private final Integer val;
    private final String desc;

    HrGradeEvaluationStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
