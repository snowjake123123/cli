package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 日程循环 枚举
 *
 * @author xiaokang
 * @since 2023-08-01
 */

@Getter
@AllArgsConstructor
public enum ScheduleCirculateCycleEnum {

    /**
     * 循环周期(0-不重复、1-每日、2-每周、3-每月、4-每年
     */
    NONE_CIRCULATE(0, "不重复"),

    EVERY_DAY(1, "每日"),

    WEEKLY(2, "每周"),

    MONTHLY(3, "每月"),

    EVERY_YEAR(4, "每年");

    private static final List<Integer> LIST =
            Arrays.stream(ScheduleCirculateCycleEnum.values()).map(ScheduleCirculateCycleEnum::getCycleType).toList();

    private static final Map<Integer, ScheduleCirculateCycleEnum> ENUM_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(ScheduleCirculateCycleEnum::getCycleType,
                    Function.identity()));

    private final int cycleType;
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return LIST.contains(value);
    }

    /**
     * 获取枚举
     *
     * @param cycleType v
     * @return true
     */
    public static ScheduleCirculateCycleEnum getCycleEnum(Integer cycleType) {
        return ENUM_MAP.get(cycleType);
    }


}
