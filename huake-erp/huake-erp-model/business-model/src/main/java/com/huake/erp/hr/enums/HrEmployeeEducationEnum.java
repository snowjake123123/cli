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
public enum HrEmployeeEducationEnum {

    /**
     * 学历
     */
    HIGH_SCHOOL(1, "高中 / 中专 / 技校"),
    JUNIOR_COLLEGE(2, "大专"),
    BACHELOR(3, "本科"),
    MASTER(4, "硕士研究生"),
    DOCTOR(5, "博士研究生");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeEducationEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    public static HrEmployeeEducationEnum getByDesc(String desc) {
        if (desc == null || desc.isBlank()) {
            return null;
        }
        for (HrEmployeeEducationEnum type : values()) {
            if (type.getDesc().equals(desc.trim())) {
                return type;
            }
        }
        return null;
    }

}
