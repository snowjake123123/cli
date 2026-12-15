package com.huake.erp.hr.enums.scheme;

import lombok.Getter;

/**
 * 考核内容标签类型
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
public enum PerfSchemeContentTypeEnum {

    OTHER(0, "其他"),
    INDICATOR(1, "指标"),
    PLAN(2, "计划"),
    TASK(3, "任务"),
    TARGET(4, "目标");

    private final Integer val;

    private final String desc;

    PerfSchemeContentTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
