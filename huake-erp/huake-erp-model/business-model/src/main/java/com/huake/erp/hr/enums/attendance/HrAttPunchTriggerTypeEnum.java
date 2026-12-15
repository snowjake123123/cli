package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 打卡触发方式。
 *
 * @author lwk
 * @since 2026-09-22
 */
@Getter
@AllArgsConstructor
public enum HrAttPunchTriggerTypeEnum {
    MANUAL(1, "手动"),
    AUTO(2, "自动");

    /**
     * 触发方式编码。
     */
    private final Integer code;

    /**
     * 触发方式名称。
     */
    private final String name;
}
