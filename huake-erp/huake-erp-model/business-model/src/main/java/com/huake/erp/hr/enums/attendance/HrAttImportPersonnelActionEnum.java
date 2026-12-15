package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤导入人员处理动作。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttImportPersonnelActionEnum {
    MATCH(1, "匹配"),
    IGNORE(2, "忽略");

    private final Integer code;
    private final String name;
}
