package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤申请可靠事件处理状态。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@AllArgsConstructor
public enum HrAttApplyEventStatusEnum {
    PENDING(1, "待处理"),
    PROCESSING(2, "处理中"),
    SUCCESS(3, "成功"),
    RETRY(4, "待重试"),
    FAILED(5, "失败待人工处理");

    private final Integer code;
    private final String name;
}
