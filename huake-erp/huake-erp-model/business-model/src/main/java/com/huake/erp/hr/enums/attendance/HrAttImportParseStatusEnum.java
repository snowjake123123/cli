package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤导入文件解析状态。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportParseStatusEnum {
    PENDING(1, "待处理"),
    PARSING(2, "解析中"),
    SUCCESS(3, "成功"),
    FAILED(4, "失败");

    private final Integer code;
    private final String name;
}
