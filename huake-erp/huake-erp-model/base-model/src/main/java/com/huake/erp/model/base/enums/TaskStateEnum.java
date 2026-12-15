package com.huake.erp.model.base.enums;

import com.google.common.collect.Lists;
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
public enum TaskStateEnum {
    PENDING(5, "待处理", "TaskStateEnum.PENDING"),
    DOING(6, "进行中", "TaskStateEnum.DOING"),
    FINISHED(7, "已完成", "TaskStateEnum.FINISHED"),
    PAUSED(8, "已暂停", "TaskStateEnum.PAUSED"),
    CLOSED(9, "已关闭", "TaskStateEnum.CLOSED");

    private final Integer value;

    private final String stateName;

    private final String i18nKey;

    public static final List<Integer> FINAL_VALUE_LIST = Lists.newArrayList(FINISHED, PAUSED, CLOSED)
            .stream().map(TaskStateEnum::getValue).toList();

    public static final List<Integer> NORMAL_TASK_LIST = Lists.newArrayList(PENDING, DOING, FINISHED, PAUSED)
            .stream().map(TaskStateEnum::getValue).toList();
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(TaskStateEnum.values()).map(TaskStateEnum::getValue).toList();


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

    public static String getKeyByValue(Integer value) {
        for (TaskStateEnum code : values()) {
            if (code.getValue().equals(value)) {
                return code.stateName;
            }
        }
        return null;
    }

    public static String getI18nKeyByValue(Integer value) {
        for (TaskStateEnum code : values()) {
            if (code.getValue().equals(value)) {
                return code.i18nKey;
            }
        }
        return null;
    }
}
