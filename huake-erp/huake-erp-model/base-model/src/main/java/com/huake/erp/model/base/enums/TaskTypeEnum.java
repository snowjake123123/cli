package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务属性 枚举
 *
 * @author zhangfan
 * @date 2024/08/25
 */
@Getter
@AllArgsConstructor
public enum TaskTypeEnum {
    CONVENTIONAL(0, "常规"),
    STANDARD(1, "标准");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> TK_TASK_CATEGORY_VALUE_LIST =
            Arrays.stream(TaskTypeEnum.values()).map(TaskTypeEnum::getValue).toList();


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return TK_TASK_CATEGORY_VALUE_LIST.contains(value);
    }


}
