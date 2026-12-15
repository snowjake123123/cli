package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班规则是否全公司默认（默认规则适用范围不可改且不可删除）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeIsDefaultEnum {
    DEFAULT(1, "全公司默认"),
    CUSTOM(2, "自定义");

    private final Integer code;
    private final String name;
}
