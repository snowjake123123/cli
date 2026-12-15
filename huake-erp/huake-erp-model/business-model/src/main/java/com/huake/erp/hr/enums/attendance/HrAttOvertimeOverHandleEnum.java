package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班超额处理方式。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeOverHandleEnum {
    NOT_COUNTED(1, "时长不计入加班"),
    FORBID_APPLY(2, "员工不可申请加班"),
    ADMIN_NOTICE(3, "管理员收到提示");

    private final Integer code;
    private final String name;
}
