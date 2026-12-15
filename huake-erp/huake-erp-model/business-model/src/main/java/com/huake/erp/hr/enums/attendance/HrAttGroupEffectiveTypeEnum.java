package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤组修改生效方式（考勤组是唯一支持次日生效的例外）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttGroupEffectiveTypeEnum {
    IMMEDIATE(1, "立即生效"),
    NEXT_DAY(2, "次日生效");

    private final Integer code;
    private final String name;
}
