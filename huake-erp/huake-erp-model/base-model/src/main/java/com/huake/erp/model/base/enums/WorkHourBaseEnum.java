package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务基础枚举
 *
 * @author zhangfan
 * @since 2024-03-29
 **/
@Getter
@AllArgsConstructor
public enum WorkHourBaseEnum {
    PLAN(1, "计划"),
    TASK(2, "任务");

    private final Integer value;
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(WorkHourBaseEnum.values()).map(WorkHourBaseEnum::getValue).toList();
    private final String plateName;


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
