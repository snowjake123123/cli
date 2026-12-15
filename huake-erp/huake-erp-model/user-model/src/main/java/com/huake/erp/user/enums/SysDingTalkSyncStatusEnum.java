package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉通讯录同步状态枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkSyncStatusEnum {

    PENDING(0, "待执行"),
    RUNNING(1, "执行中"),
    SUCCESS(2, "成功"),
    FAILED(3, "失败"),
    CANCELLED(4, "取消");

    private final Integer value;
    private final String description;
}
