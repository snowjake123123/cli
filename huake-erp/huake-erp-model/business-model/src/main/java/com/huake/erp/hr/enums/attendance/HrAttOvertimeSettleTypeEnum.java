package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 加班结算方式。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttOvertimeSettleTypeEnum {
    OVERTIME_PAY(1, "加班费"),
    TO_COMP_LEAVE(2, "转调休"),
    EMPLOYEE_SELECT(3, "员工申请时选择"),
    RECORD_ONLY(4, "仅记录");

    private final Integer code;
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttOvertimeSettleTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getName();
            }
        }
        return null;
    }
}
