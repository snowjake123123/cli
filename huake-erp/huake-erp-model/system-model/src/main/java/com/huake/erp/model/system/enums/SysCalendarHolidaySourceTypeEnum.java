package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 日历节日数据来源枚举
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@AllArgsConstructor
public enum SysCalendarHolidaySourceTypeEnum {

    NAGER_DATE(1, "NAGER_DATE"),
    CN_OFFICIAL(2, "CN_OFFICIAL"),
    CN_STATIC_RULE(3, "CN_STATIC_RULE"),
    SCRIPT(4, "SCRIPT"),
    SPECIFIED_RULE(5, "SPECIFIED_RULE");

    private final Integer value;
    private final String code;

    public static SysCalendarHolidaySourceTypeEnum getByValue(Integer value) {
        return Arrays.stream(values())
                .filter(item -> Objects.equals(item.getValue(), value))
                .findFirst()
                .orElse(null);
    }

    public static SysCalendarHolidaySourceTypeEnum getByCode(String code) {
        if (Objects.isNull(code)) {
            return null;
        }
        String actualCode = code.trim();
        return Arrays.stream(values())
                .filter(item -> item.getCode().equalsIgnoreCase(actualCode))
                .findFirst()
                .orElse(null);
    }

    public static String getCode(Integer value) {
        SysCalendarHolidaySourceTypeEnum typeEnum = getByValue(value);
        return Objects.isNull(typeEnum) ? null : typeEnum.getCode();
    }
}
