package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班日期类型。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeDateTypeEnum {
    WORKDAY(1, "工作日"),
    RESTDAY(2, "休息日"),
    HOLIDAY(3, "节假日");

    private final Integer code;
    private final String name;
}
