package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 打卡位置校验方式（仅表达按 GPS 或 Wi-Fi 命中考勤点，自动/手动与是否外勤由其他字段表达）。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttPunchMethodEnum {
    LOCATION(1, "定位"),
    WIFI(2, "Wi-Fi");

    /**
     * 打卡方式编码。
     */
    private final Integer code;

    /**
     * 打卡方式名称。
     */
    private final String name;
}
