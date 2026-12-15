package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 职级评估参数选项枚举
 * 用于HrGradeReviewSettingDto的enabledParams字段
 * 注意：enabledParams包含某枚举时表示该限制已启用
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
public enum HrReviewParamEnum {

    /** 评委评分明细相互不可见（enabled时评委间不可互看） */
    COMMITTEE_MUTUAL_HIDDEN(1, "评委评分明细相互不可见"),
    /** 评分明细对员工不可见（enabled时员工不可看评分明细） */
    EMPLOYEE_DETAIL_HIDDEN(2, "评委评分对员工不可见"),
    /** 允许员工查看评估总分（enabled时员工可看总分） */
    EMPLOYEE_TOTAL_VISIBLE(3, "允许员工查看评估总分");

    private final Integer code;
    private final String desc;

    HrReviewParamEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
