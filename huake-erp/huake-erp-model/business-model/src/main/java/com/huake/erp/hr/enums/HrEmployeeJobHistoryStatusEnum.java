package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 任职履历状态
 *
 * @author jiangzc
 * @since 2026-10-20
 */
@Getter
public enum HrEmployeeJobHistoryStatusEnum {

    ON_JOB(1, "在职"),
    RESIGNED(2, "已离职"),
    RETIRED(3, "已退休");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeJobHistoryStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
