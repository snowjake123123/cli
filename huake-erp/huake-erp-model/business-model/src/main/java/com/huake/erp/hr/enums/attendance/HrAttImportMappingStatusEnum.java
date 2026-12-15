package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 导入人员映射状态。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportMappingStatusEnum {
    MATCHED(1, "已匹配"),
    PENDING(2, "待确认"),
    IGNORED(3, "已忽略");

    private final Integer code;
    private final String name;
}
