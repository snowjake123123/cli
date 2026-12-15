package com.huake.erp.fms.filing.enums;

import lombok.Getter;

/**
 * 退税备案库预警时间点。
 *
 * <p>时间计算标准（产品确认口径）：1周=7天、1月=30天，统一按"天"计时——
 * 各预警点相对退税到账日的偏移量为固定天数：AFTER_1_MONTH=+30天、AFTER_2_MONTH=+60天、
 * AFTER_3_MONTH=+90天、CUSTOM=customValue×单位系数（1日=1/1周=7/1月=30），
 * 不使用日历月语义；与列表逾期标记口径一致（FilingOverdueUnitEnum 类注释）。</p>
 */
@Getter
public enum FilingWarnPointEnum {

    /**
     * 退税后 1 个月。
     */
    AFTER_1_MONTH("AFTER_1_MONTH", "退税后1个月"),

    /**
     * 退税后 2 个月。
     */
    AFTER_2_MONTH("AFTER_2_MONTH", "退税后2个月"),

    /**
     * 退税后 3 个月。
     */
    AFTER_3_MONTH("AFTER_3_MONTH", "退税后3个月"),

    /**
     * 自定义时间点，勾选时须填写自定义时间数值与单位。
     */
    CUSTOM("CUSTOM", "自定义");

    private final String value;

    private final String desc;

    FilingWarnPointEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static FilingWarnPointEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        for (FilingWarnPointEnum e : values()) {
            if (e.value.equals(value)) {
                return e;
            }
        }
        return null;
    }
}
