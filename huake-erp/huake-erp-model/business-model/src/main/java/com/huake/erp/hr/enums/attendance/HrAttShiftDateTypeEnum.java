package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 班次日期类型。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttShiftDateTypeEnum {
    WORKDAY(1, "工作日"),
    RESTDAY(2, "休息日");

    private final Integer code;
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttShiftDateTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getName();
            }
        }
        return null;
    }
}
