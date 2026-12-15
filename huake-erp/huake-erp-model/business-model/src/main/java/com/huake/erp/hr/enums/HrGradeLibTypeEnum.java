package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 标准库类型枚举
 *
 * @author lwk
 * @since 2026-06-22
 */
@Getter
public enum HrGradeLibTypeEnum {

    ITEM_LIB(1, "入围标准"),
    DIMENSION_LIB(2, "关键维度");

    private final Integer val;
    private final String desc;

    HrGradeLibTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
