package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 导入行冲突处理动作。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportConflictActionEnum {
    IGNORE(1, "忽略"),
    OVERWRITE(2, "覆盖");

    private final Integer code;
    private final String name;
}
