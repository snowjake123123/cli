package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤组人员范围模式。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttScopeModeEnum {
    ALL(1, "全部"),
    CUSTOM(2, "自定义范围"),
    NONE(3, "无");

    private final Integer code;
    private final String name;
}
