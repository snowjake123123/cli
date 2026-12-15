package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 周期结束类型枚举
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@AllArgsConstructor
public enum ScheduleEndTypeEnum {
    INFINITELY(0, "无限重复"),
    END(1, "终止于某天"),
    LIMIT(2, "限定次数");
    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(ScheduleEndTypeEnum.values()).map(ScheduleEndTypeEnum::getValue).toList();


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
