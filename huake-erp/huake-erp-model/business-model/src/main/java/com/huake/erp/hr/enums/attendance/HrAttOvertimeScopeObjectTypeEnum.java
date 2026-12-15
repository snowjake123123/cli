package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班规则适用范围对象类型。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeScopeObjectTypeEnum {
    DEPT(1, "部门"),
    USER(2, "人员");

    private final Integer code;
    private final String name;
}
