package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 分制类型枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeScoreTypeEnum {

    FIVE_POINT(1, "5分制"),
    CUSTOM(2, "自定义分制");

    private final Integer val;
    private final String desc;

    HrGradeScoreTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
