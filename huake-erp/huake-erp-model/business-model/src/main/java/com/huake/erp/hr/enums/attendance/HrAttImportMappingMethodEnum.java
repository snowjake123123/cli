package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤导入人员映射方式。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttImportMappingMethodEnum {
    AUTO(1, "自动"),
    MANUAL(2, "手动"),
    IGNORE(3, "忽略");

    private final Integer code;
    private final String name;
}
