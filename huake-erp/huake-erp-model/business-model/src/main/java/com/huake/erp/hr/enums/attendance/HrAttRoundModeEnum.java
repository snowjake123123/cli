package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期发放数量取整规则。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttRoundModeEnum {
    NONE(1, "不取整"),
    FLOOR(2, "向下取整"),
    CEILING(3, "向上取整"),
    HALF_UP(4, "四舍五入");

    private final Integer code;
    private final String name;
}
