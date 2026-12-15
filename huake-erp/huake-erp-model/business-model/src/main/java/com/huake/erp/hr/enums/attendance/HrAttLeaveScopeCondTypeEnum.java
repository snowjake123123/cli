package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期适用人员条件类型。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttLeaveScopeCondTypeEnum {
    DEPT(1, "部门"),
    USER(2, "人员"),
    ROLE(3, "角色"),
    GENDER(4, "性别");

    private final Integer code;
    private final String name;
}
