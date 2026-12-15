package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 绩效指标信息类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Getter
public enum PerfIndicatorInfoTypeEnum {

    /**
     * 人员类别
     */
    WEIGHT(0, "权重"),
    SOURCE(1, "来源"),
    TAG(2, "标签");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    PerfIndicatorInfoTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
