package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤事件结果。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttEventResultEnum {
    NORMAL(1, "正常"),
    LATE(2, "迟到"),
    SEVERE_LATE(3, "严重迟到"),
    ABSENT_LATE(4, "旷工迟到"),
    EARLY(5, "早退");

    /**
     * 结果编码。
     */
    private final Integer code;

    /**
     * 结果名称。
     */
    private final String name;

    /**
     * 按编码获取事件结果。
     *
     * @param code 结果编码
     * @return 事件结果
     */
    public static HrAttEventResultEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
