package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤设备绑定状态枚举。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttDeviceBindStatusEnum {

    /** 有效 */
    ACTIVE(1, "有效"),
    /**
     * 已失效：员工离职或组织用户被禁用，历史证据保留。
     */
    EXPIRED(2, "已失效"),
    /** 已解绑 */
    UNBOUND(3, "已解绑");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttDeviceBindStatusEnum fromValue(Integer code) {
        for (HrAttDeviceBindStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
