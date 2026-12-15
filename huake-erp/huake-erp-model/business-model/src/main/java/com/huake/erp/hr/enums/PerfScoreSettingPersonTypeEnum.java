package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 绩效设置评估人类型
 *
 * @author heyangyang
 * @since 2024-08-23
 */
@Getter
public enum PerfScoreSettingPersonTypeEnum {

    SECOND_SUPERIOR(0, "二级主管"),

    DIRECT_SUPERIOR(1, "直属主管"),

    SUBORDINATE_SUPERIOR(2, "分属主管"),

    CUSTOM(3, "自定义");

    private final String desc;

    private final Integer value;

    PerfScoreSettingPersonTypeEnum(int value, String desc) {
        this.desc = desc;
        this.value = value;
    }

}
