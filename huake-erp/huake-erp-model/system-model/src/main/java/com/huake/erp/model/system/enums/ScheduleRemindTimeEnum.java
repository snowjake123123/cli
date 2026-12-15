package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 日程循环 枚举
 *
 * @author xiaokang
 * @since 2023-08-01
 */

@Getter
@AllArgsConstructor
public enum ScheduleRemindTimeEnum {

    /**
     * 提醒时间 不提醒、开始前15分钟、开始前30分、开始前1小时、开始前24小时
     */
    FIFTEEN_MINUTES(15, "提前15分钟", "15 minutes in advance"),

    HALF_AN_HOUR(30, "提前30分钟", "30 minutes in advance"),

    ONE_HOUR(60, "提前1小时", "1 hour in advance"),

    THREE_HOUR(180, "提前3小时", "3 hours in advance"),

    ONE_DAY(1440, "提前24小时", "24 hours in advance");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(ScheduleRemindTimeEnum.values()).map(ScheduleRemindTimeEnum::getMinuter).toList();
    private final int minuter;
    private final String description;
    private final String enDescription;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


}
