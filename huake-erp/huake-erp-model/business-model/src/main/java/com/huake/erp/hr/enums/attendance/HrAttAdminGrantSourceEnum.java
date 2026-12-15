package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤管理员授权来源。
 *
 * <p>快捷授权：新增普通用户时直授三个考勤菜单权限，移除时只撤销该来源权限；
 * 总经理固有权限：总经理始终保留权限，新增/移除跳过授权与撤权动作（PRD 3.1.4.1）。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttAdminGrantSourceEnum {
    QUICK_GRANT(1, "考勤管理员快捷授权"),
    GM_INHERENT(2, "总经理固有权限");

    private final Integer code;
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttAdminGrantSourceEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getName();
            }
        }
        return null;
    }
}
