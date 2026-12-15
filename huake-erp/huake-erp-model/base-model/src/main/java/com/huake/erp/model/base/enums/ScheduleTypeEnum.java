package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 计划状态枚举
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@AllArgsConstructor
public enum ScheduleTypeEnum {
    NO(0, "不重复"),
    DAILY(1, "每天"),
    WEEKLY(2, "每周"),
    MONTHLY(3, "每月"),
    YEARLY(4, "每年"),
    CUSTOM(5, "自定义"),
    WORKLY(6, "工作日"),
    NEW(7, "新建");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(ScheduleTypeEnum.values()).map(ScheduleTypeEnum::getValue).toList();


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

}
