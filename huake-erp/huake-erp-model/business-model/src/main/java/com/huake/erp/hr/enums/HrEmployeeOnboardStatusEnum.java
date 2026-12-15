package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 员工学历枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-03
 */
@Getter
public enum HrEmployeeOnboardStatusEnum {

    /**
     * 学历
     */
    PENDING_ONBOARDING(1, "待入职"),
    EMPLOYED(2, "已入职"),
    BACHELOR(3, "已取消");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeOnboardStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
