package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤事件类型。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttEventTypeEnum {
    ON_DUTY(1, "上班"),
    OFF_DUTY(2, "下班"),
    MAKE_UP(3, "补卡");

    /**
     * 类型编码。
     */
    private final Integer code;

    /**
     * 类型名称。
     */
    private final String name;
}
