package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务来源 0：新增，1下发生成
 *
 * @author lwk
 * @date 2024/10/31
 */
@Getter
@AllArgsConstructor
public enum TaskSourceEnum {
    INSERT(0, "新增"),
    ISSUE(1, "下发");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> TK_TASK_CATEGORY_VALUE_LIST =
            Arrays.stream(TaskSourceEnum.values()).map(TaskSourceEnum::getValue).toList();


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
