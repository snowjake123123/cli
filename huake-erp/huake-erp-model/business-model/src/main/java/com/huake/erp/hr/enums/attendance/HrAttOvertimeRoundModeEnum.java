package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班时长取整方式。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeRoundModeEnum {
    ROUND_DOWN(1, "向下取整"),
    ROUND_UP(2, "向上取整"),
    HALF_UP(3, "四舍五入");

    private final Integer code;
    private final String name;
}
