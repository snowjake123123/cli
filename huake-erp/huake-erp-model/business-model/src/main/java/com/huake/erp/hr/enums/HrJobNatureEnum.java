package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 工作性质类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-03
 */
@Getter
public enum HrJobNatureEnum {

    /**
     * 工作性质
     */
    FULL_TIME(1, "全职"),
    PART_TIME(2, "兼职"),
    INTERNSHIP(3, "实习"),
    LABOR_DISPATCH(4, "劳务派遣"),
    OUTSOURCING(5, "外包"),
    REHIRE_AFTER_RETIREMENT(6, "退休返聘"),
    CONSULTANT(8, "顾问"),
    OTHER(9, "其他");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrJobNatureEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    // 根据 中文名称 获取枚举
    public static HrJobNatureEnum getByDesc(String desc) {
        if (desc == null || desc.trim().isEmpty()) {
            return null;
        }
        for (HrJobNatureEnum e : values()) {
            if (e.getDesc().equals(desc.trim())) {
                return e;
            }
        }
        return null;
    }

}
