package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 日历节日日期状态枚举
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@AllArgsConstructor
public enum SysCalendarHolidayDayStatusEnum {

    NONE(0, null, 30),
    REST(1, "SysCalendarHolidayDayStatusEnum.REST", 20),
    WORK(2, "SysCalendarHolidayDayStatusEnum.WORK", 10);

    private final Integer value;
    private final String i18nKey;
    private final Integer sortNo;

    public static SysCalendarHolidayDayStatusEnum getByValue(Integer value) {
        return Arrays.stream(values())
                .filter(item -> Objects.equals(item.getValue(), value))
                .findFirst()
                .orElse(NONE);
    }

    public static String getI18nKey(Integer value) {
        return getByValue(value).getI18nKey();
    }

    public static Integer getSortNo(Integer value) {
        return getByValue(value).getSortNo();
    }
}
