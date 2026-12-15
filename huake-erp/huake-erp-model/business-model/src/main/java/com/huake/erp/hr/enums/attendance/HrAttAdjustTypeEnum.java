package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤记录调整类型。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttAdjustTypeEnum {
    ADD(1, "新增"),
    UPDATE(2, "更新");

    private final Integer code;
    private final String name;
}
