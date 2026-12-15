package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期余额批次状态（仅两态，余额为0或过期不派生新状态，PRD 3.4.13.2）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttBalanceStatusEnum {
    REVOKED(1, "已撤回"),
    ACTIVE(2, "生效中");

    private final Integer code;
    private final String name;
}
