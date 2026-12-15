package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务类型枚举
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@AllArgsConstructor
public enum TaskLevelEnum {
    MY_TASK(0, "员工"),
    GROUP_TASK(1, "团队"),
    COMPANY_TASK(2, "公司");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> TK_TASK_TYPE_VALUE_LIST =
            Arrays.stream(TaskLevelEnum.values()).map(TaskLevelEnum::getValue).toList();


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
