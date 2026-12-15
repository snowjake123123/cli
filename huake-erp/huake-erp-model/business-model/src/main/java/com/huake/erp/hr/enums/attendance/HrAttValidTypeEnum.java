package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期发放有效期类型。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttValidTypeEnum {
    PERIOD_END(1, "发放周期结束后失效"),
    YEARLY_DATE(2, "每年指定日期失效"),
    CARRY_OVER(3, "到期累计");

    private final Integer code;
    private final String name;
}
