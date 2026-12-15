package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期余额批次发放来源。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttBalanceSourceEnum {
    SYSTEM_GRANT(1, "系统发放"),
    MANUAL(2, "手动发放"),
    OVERTIME_TRANSFER(3, "加班转入"),
    IMPORT(4, "导入"),
    REFUND(5, "退回");

    private final Integer code;
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttBalanceSourceEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getName();
            }
        }
        return null;
    }
}
