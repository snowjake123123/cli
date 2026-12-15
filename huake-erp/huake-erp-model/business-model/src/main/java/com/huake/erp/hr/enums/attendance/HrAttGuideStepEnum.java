package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 基础设置配置指引步骤（PRD 3.1.3 固定顺序）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttGuideStepEnum {
    ADMIN(1, "管理员"),
    SHIFT(2, "班次"),
    GROUP(3, "考勤组"),
    LEAVE(4, "假期"),
    OVERTIME(5, "加班"),
    HOLIDAY(6, "节假日"),
    ANTI_CHEAT(7, "防作弊");

    private final Integer code;
    private final String name;
}
