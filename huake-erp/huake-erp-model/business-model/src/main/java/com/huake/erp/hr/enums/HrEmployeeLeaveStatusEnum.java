package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 离职状态
 *
 * @author lwk
 * @version 1.0
 * @since 2026-05-22
 */
@Getter
public enum HrEmployeeLeaveStatusEnum {

    WAIT_LEAVE(1, "待离职"),
    LEFT(2, "已离职");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeLeaveStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
