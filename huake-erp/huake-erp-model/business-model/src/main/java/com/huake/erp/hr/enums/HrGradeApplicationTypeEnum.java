package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 职级申请类型枚举
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeApplicationTypeEnum {

    PROMOTION(1, "晋升"),
    DEMOTION(2, "降级"),
    TRANSFER(3, "平调");

    private final Integer val;
    private final String desc;

    HrGradeApplicationTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
    public static HrGradeApplicationTypeEnum getByVal(Integer val) {
        if (Objects.isNull(val)) {
            return null;
        }
        for (HrGradeApplicationTypeEnum e : values()) {
            if (e.getVal().equals(val)) {
                return e;
            }
        }
        return null;
    }
}
