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
public enum HrEmployeeRegularStatusEnum {

    /**
     * 学历
     */
    PENDING_REGULAR(1, "待转正"),
    REGULARIZATION(2, "已转正");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeRegularStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    public static HrEmployeeRegularStatusEnum getByVal(Integer val) {
        if (val == null) {
            return null;
        }
        for (HrEmployeeRegularStatusEnum type : values()) {
            if (type.getVal().equals(val)) {
                return type;
            }
        }
        return null;
    }
}
