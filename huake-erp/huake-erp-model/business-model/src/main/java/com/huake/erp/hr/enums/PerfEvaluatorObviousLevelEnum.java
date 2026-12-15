package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 等级类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
public enum PerfEvaluatorObviousLevelEnum {

    OBVIOUS(0, "自评"),
    FIRST_LEVEL(1, "一级评价"),
    SECOND_LEVEL(2, "二级评价");

    private final String desc;
    private final Integer val;

    PerfEvaluatorObviousLevelEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
