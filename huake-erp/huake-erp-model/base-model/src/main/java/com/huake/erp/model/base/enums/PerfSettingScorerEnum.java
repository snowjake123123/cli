package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考核人设置
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@AllArgsConstructor
public enum PerfSettingScorerEnum {

    IMMEDIATE_SUPERVISOR(1, "直属主管"),

    SUB_SUPERVISOR(2, "分属主管"),

    CUSTOM(3, "自定义");

    private final int value;

    private final String desc;

}
