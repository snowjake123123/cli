package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 上班考勤结果。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttOnStatusEnum {
    UNKNOWN(1, "未知"),
    NORMAL(2, "正常"),
    LATE(3, "迟到"),
    MISSING(4, "缺卡"),
    ABNORMAL(5, "异常");

    private final Integer code;
    private final String name;

    /**
     * 按编码获取上班考勤结果。
     *
     * @param code 结果编码
     * @return 上班考勤结果
     */
    public static HrAttOnStatusEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
