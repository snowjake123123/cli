package com.huake.erp.fms.filing.enums;

import lombok.Getter;

/**
 * 退税备案库预警逾期规则时间单位。
 *
 * <p>时间计算标准（产品确认口径）：1周=7天、1月=30天，统一按"天"计时，不使用日历月语义——
 * 列表逾期标记（FmsTaxRefundFilingService.OVERDUE_UNIT_DAYS 换算总天数）与
 * 预警点日期计算（预警提醒定时任务②）共用此口径，保证两处判定一致。</p>
 */
@Getter
public enum FilingOverdueUnitEnum {

    /**
     * 日。
     */
    DAY(1, "日"),

    /**
     * 周。
     */
    WEEK(2, "周"),

    /**
     * 月，默认单位。
     */
    MONTH(3, "月");

    private final int value;

    private final String desc;

    FilingOverdueUnitEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static FilingOverdueUnitEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (FilingOverdueUnitEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
