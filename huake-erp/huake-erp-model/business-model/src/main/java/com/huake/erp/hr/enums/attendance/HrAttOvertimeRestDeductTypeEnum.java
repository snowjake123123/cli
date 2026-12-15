package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班扣除休息时间方式。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeRestDeductTypeEnum {
    NONE(1, "不扣除"),
    FIXED_REST(2, "固定休息时段");

    private final Integer code;
    private final String name;
}
