package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤组人员范围用途。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttScopeUsageEnum {
    NEED_PUNCH(1, "需要打卡"),
    NO_PUNCH(2, "无需打卡");

    private final Integer code;
    private final String name;
}
