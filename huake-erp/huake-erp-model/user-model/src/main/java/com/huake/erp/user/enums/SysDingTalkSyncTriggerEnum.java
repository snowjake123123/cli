package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 钉钉通讯录同步触发来源枚举
 *
 * @author lwk
 * @since 2026-07-22
 */
@Getter
@AllArgsConstructor
public enum SysDingTalkSyncTriggerEnum {

    INITIAL(1, "首次"),
    MANUAL(2, "手工"),
    SCHEDULED(3, "定时"),
    RETRY(4, "重试");

    private final Integer value;
    private final String description;
}
