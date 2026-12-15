package com.huake.erp.hr.enums.scheme;

import lombok.Getter;

/**
 * 考核周期类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
public enum PerfSchemeCycleTypeEnum {

    MONTHLY(0, "月度"),
    FIRST_QUARTER(1, "第一季度"),
    SECOND_QUARTER(2, "第二季度"),
    THIRD_QUARTER(3, "第三季度"),
    FOURTH_QUARTER(4, "第四季度"),
    ANNUAL(5, "年度");

    private final Integer val;

    private final String desc;

    PerfSchemeCycleTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    public static String getDesc(Integer val) {
        PerfSchemeCycleTypeEnum type = fromValue(val);
        return type == null ? null : type.desc;
    }

    /**
     * 根据考核周期值获取类型。
     */
    public static PerfSchemeCycleTypeEnum fromValue(Integer val) {
        for (PerfSchemeCycleTypeEnum type : values()) {
            if (type.val.equals(val)) {
                return type;
            }
        }
        return null;
    }

}
