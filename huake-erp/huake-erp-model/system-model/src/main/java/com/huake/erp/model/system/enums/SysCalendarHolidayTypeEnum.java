package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 日历节日类型枚举
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@AllArgsConstructor
public enum SysCalendarHolidayTypeEnum {

    PUBLIC_HOLIDAY(1, "SysCalendarHolidayTypeEnum.PUBLIC_HOLIDAY", 30),
    TRADITIONAL(4, "SysCalendarHolidayTypeEnum.TRADITIONAL", 100),
    MEMORIAL(5, "SysCalendarHolidayTypeEnum.MEMORIAL", 120),
    INTERNATIONAL(6, "SysCalendarHolidayTypeEnum.INTERNATIONAL", 120),
    RELIGIOUS(7, "SysCalendarHolidayTypeEnum.RELIGIOUS", 130),
    OBSERVANCE(8, "SysCalendarHolidayTypeEnum.OBSERVANCE", 140);

    private final Integer value;
    private final String i18nKey;
    private final Integer defaultSortNo;

    public static SysCalendarHolidayTypeEnum getByValue(Integer value) {
        return Arrays.stream(values())
                .filter(item -> Objects.equals(item.getValue(), value))
                .findFirst()
                .orElse(null);
    }

    public static String getI18nKey(Integer value) {
        SysCalendarHolidayTypeEnum typeEnum = getByValue(value);
        return Objects.isNull(typeEnum) ? null : typeEnum.getI18nKey();
    }

    public static Integer getDefaultSortNo(Integer value) {
        SysCalendarHolidayTypeEnum typeEnum = getByValue(value);
        return Objects.isNull(typeEnum) ? 999 : typeEnum.getDefaultSortNo();
    }
}
