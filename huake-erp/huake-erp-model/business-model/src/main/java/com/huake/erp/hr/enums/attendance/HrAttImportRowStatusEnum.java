package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 导入行处理状态。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportRowStatusEnum {
    PARSED(1, "已解析"),
    MAPPING(2, "待映射"),
    CONFIRMING(3, "待确认"),
    PENDING(4, "待导入"),
    PROCESSING(5, "处理中"),
    COMPLETED(6, "已完成");

    private final Integer code;
    private final String name;
}
