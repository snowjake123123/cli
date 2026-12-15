package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤导入批次状态。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportBatchStatusEnum {
    PARSING(1, "解析中"),
    MAPPING(2, "待映射"),
    CONFIRMING(3, "待确认"),
    IMPORTING(4, "导入中"),
    SUCCESS(5, "成功"),
    PART_SUCCESS(6, "部分成功"),
    FAILED(7, "失败");

    private final Integer code;
    private final String name;
}
