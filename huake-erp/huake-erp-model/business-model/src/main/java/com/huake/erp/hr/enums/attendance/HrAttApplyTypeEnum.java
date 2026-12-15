package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤申请类型。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@AllArgsConstructor
public enum HrAttApplyTypeEnum {
    LEAVE(1, "请假"),
    OUT(2, "外出"),
    TRAVEL(3, "出差"),
    OVERTIME(4, "加班"),
    PATCH(5, "补卡");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析申请类型。
     *
     * @param code 申请类型编码
     * @return 申请类型，不存在时返回 {@code null}
     */
    public static HrAttApplyTypeEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(item -> item.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}
