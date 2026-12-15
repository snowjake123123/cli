package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 修改假期余额方向（PRD 3.4.13.3「修改数量」＝增加余额／减少余额单选）。
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@AllArgsConstructor
public enum HrAttBalanceAdjustDirectionEnum {
    INCREASE(1, "增加余额"),
    DECREASE(2, "减少余额");

    private final Integer code;
    private final String name;
}
