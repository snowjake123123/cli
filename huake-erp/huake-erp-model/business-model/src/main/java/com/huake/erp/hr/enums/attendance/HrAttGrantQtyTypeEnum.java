package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期发放数量类型。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttGrantQtyTypeEnum {
    FIXED(1, "固定额度"),
    SENIORITY(2, "按照司龄"),
    WORK_YEARS(3, "按照工龄");

    private final Integer code;
    private final String name;
}
