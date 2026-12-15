package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤操作日志模块枚举。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttLogModuleEnum {
    /**
     * 基础设置
     */
    BASIC_SETTING(1, "基础设置"),
    /**
     * 考勤组
     */
    GROUP(2, "考勤组"),
    /**
     * 班次设置
     */
    SHIFT(3, "班次设置"),
    /**
     * 假期设置
     */
    LEAVE_TYPE(4, "假期设置"),
    /**
     * 加班规则
     */
    OVERTIME_RULE(5, "加班规则"),
    /**
     * 节假日
     */
    HOLIDAY(6, "节假日"),
    /**
     * 防作弊
     */
    ANTI_CHEAT(7, "防作弊");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttLogModuleEnum fromValue(Integer code) {
        for (HrAttLogModuleEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
