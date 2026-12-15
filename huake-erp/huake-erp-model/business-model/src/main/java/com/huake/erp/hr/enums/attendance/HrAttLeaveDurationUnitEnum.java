package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期请假时长单位。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttLeaveDurationUnitEnum {
    DAY(1, "天"),
    HALF_DAY(2, "半天"),
    HOUR(3, "小时");

    private final Integer code;
    private final String name;

    /**
     * 按编码取枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttLeaveDurationUnitEnum getByCode(Integer code) {
        for (HrAttLeaveDurationUnitEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        HrAttLeaveDurationUnitEnum e = getByCode(code);
        return e == null ? null : e.getName();
    }
}
