package com.huake.erp.fms.filing.enums;

import lombok.Getter;

/**
 * 退税备案库预警提醒人类型（四选一）。
 */
@Getter
public enum WarnRemindTypeEnum {

    /**
     * 指定人员。
     */
    USER(1, "指定人员"),

    /**
     * 指定岗位。
     */
    POST(2, "指定岗位"),

    /**
     * 指定部门。
     */
    DEPT(3, "指定部门"),

    /**
     * 指定角色。
     */
    ROLE(4, "指定角色");

    private final int value;

    private final String desc;

    WarnRemindTypeEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static WarnRemindTypeEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (WarnRemindTypeEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
