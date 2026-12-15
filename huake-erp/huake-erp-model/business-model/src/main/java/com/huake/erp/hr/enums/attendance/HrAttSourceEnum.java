package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤数据来源。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttSourceEnum {
    NATIVE(1, "原生"),
    DING_TALK(2, "钉钉"),
    TEMPLATE(3, "久火模板"),
    ADMIN(4, "管理员");

    private final Integer code;
    private final String name;
}
