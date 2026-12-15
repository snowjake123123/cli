package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 负责人类型 0：员工 1：岗位 2：部门
 *
 * @author lw
 * @date 2024/11/05
 */
@Getter
@AllArgsConstructor
public enum TaskMainTypeEnum {
    EMPLOYEE(0, "员工"),
    POST(1, "岗位"),
    DEPARTMENT(2, "部门");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> TK_TASK_TYPE_VALUE_LIST =
            Arrays.stream(TaskMainTypeEnum.values()).map(TaskMainTypeEnum::getValue).toList();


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
