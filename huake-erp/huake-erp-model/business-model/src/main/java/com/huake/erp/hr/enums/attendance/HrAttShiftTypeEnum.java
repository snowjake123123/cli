package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 班次类型。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttShiftTypeEnum {
    FIXED(1, "固定时间班次"),
    FLEXIBLE(2, "弹性时间班次");

    private final Integer code;
    private final String name;
}
