package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤方式（冗余列，支持列表漏斗与排序；0 为未配置，见 DDL）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttGroupPunchModeEnum {
    NONE(0, "未配置"),
    PLACE(1, "地点"),
    WIFI(2, "Wi-Fi"),
    PLACE_WIFI(3, "地点+Wi-Fi");

    private final Integer code;
    private final String name;
}
