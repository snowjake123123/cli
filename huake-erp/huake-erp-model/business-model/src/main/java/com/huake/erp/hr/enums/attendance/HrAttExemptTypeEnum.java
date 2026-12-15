package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤节点豁免类型。
 *
 * <p>对应 {@code hr_att_day_node.exempt_type}，仅在 {@code exempt_flag=1} 时有值。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@AllArgsConstructor
public enum HrAttExemptTypeEnum {
    LEAVE_COVER(1, "请假覆盖"),
    OUT_COVER(2, "外出覆盖"),
    TRAVEL_COVER(3, "出差覆盖"),
    CHANGE_EXEMPT(4, "异动豁免"),
    NO_PUNCH_DAY(5, "无需打卡日");

    private final Integer code;

    private final String name;

    /**
     * 按编码解析豁免类型。
     *
     * @param code 豁免类型编码
     * @return 豁免类型，不存在时返回 {@code null}
     */
    public static HrAttExemptTypeEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(item -> item.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}