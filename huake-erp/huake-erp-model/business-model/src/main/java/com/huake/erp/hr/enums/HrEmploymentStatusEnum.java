package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 雇用状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-03
 */
@Getter
public enum HrEmploymentStatusEnum {

    /**
     * 员工状态
     */
    PROBATION(1, "试用期"),
    REGULAR(2, "已转正"),
    RESIGNED(3, "已离职"),
    RETIRED(4, "退休"),
    WAITING_POST(5, "待岗/停工");


    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmploymentStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    public static HrEmploymentStatusEnum getByDesc(String desc) {
        if (desc == null || desc.trim().isEmpty()) {
            return null;
        }
        for (HrEmploymentStatusEnum e : values()) {
            if (e.getDesc().equals(desc.trim())) {
                return e;
            }
        }
        return null;
    }

    public static HrEmploymentStatusEnum getByVal(Integer val) {
        if (Objects.isNull(val)) {
            return null;
        }
        for (HrEmploymentStatusEnum e : values()) {
            if (e.getVal().equals(val)) {
                return e;
            }
        }
        return null;
    }

}
