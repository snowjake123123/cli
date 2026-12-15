package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 下班考勤结果。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttOffStatusEnum {
    UNKNOWN(1, "未知"),
    NORMAL(2, "正常"),
    EARLY(3, "早退"),
    MISSING(4, "缺卡"),
    ABNORMAL(5, "异常");

    private final Integer code;
    private final String name;

    /**
     * 按编码获取下班考勤结果。
     *
     * @param code 结果编码
     * @return 下班考勤结果
     */
    public static HrAttOffStatusEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
