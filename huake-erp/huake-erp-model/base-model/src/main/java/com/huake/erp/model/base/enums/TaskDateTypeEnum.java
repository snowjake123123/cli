package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务时间类型枚举
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@AllArgsConstructor
public enum TaskDateTypeEnum {
    create_time(0, "创建时间"),
    plan_begin_time(1, "计划开始时间"),
    plan_end_time(2, "计划结束时间"),
    expected_time(3, "任务期望完成时间"),
    actual_start_time(4, "实际开始时间"),
    actual_end_time(5, "实际完成时间");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> TK_TASK_TYPE_VALUE_LIST =
            Arrays.stream(TaskDateTypeEnum.values()).map(TaskDateTypeEnum::getValue).toList();


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return TK_TASK_TYPE_VALUE_LIST.contains(value);
    }

}
