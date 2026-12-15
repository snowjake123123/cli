package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤节点来源。
 *
 * <p>对应 {@code hr_att_day_node.node_source}，标识节点由哪条规则产生。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@AllArgsConstructor
public enum HrAttNodeSourceEnum {
    SHIFT_SEGMENT(1, "班次时段"),
    LEAVE_BOUNDARY(2, "请假边界"),
    OUT_BOUNDARY(3, "外出边界"),
    TRAVEL_BOUNDARY(4, "出差边界"),
    OVERTIME_APPLY(5, "加班申请"),
    OVERTIME_RULE_SEGMENT(6, "加班规则时段"),
    CHANGE_EXEMPT(7, "异动豁免");

    private final Integer code;

    private final String name;

    /**
     * 按编码解析节点来源。
     *
     * @param code 节点来源编码
     * @return 节点来源，不存在时返回 {@code null}
     */
    public static HrAttNodeSourceEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(item -> item.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}