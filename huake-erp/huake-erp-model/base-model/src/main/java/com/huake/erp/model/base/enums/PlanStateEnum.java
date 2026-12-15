package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 计划状态枚举
 *
 * @author zhangfan
 * @since 2024-03-30
 **/
@Getter
@AllArgsConstructor
public enum PlanStateEnum {
    PENDING(5, "未开始"),
    DOING(6, "进行中"),
    FINISHED(7, "已完成"),
    CLOSED(9, "已取消");
    private final Integer value;
    private final String stateName;
    /**
     * 获取值集合
     */
    private static final List<Integer> PLAN_STATE_VALUE_LIST =
            Arrays.stream(PlanStateEnum.values()).map(PlanStateEnum::getValue).toList();

    private static final Map<Integer, PlanStateEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(PlanStateEnum::getValue, Function.identity()));


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PLAN_STATE_VALUE_LIST.contains(value);
    }

    /**
     * 获取枚举
     *
     * @param value 值
     * @return 枚举
     */
    public static PlanStateEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

}
