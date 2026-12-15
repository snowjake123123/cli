package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 日常来源
 *
 * @author alan
 * @since 2024-03-28
 */
@Getter
@AllArgsConstructor
public enum ScheduleSourceEnum {

    CUSTOMER(0, "客户"),
    CARRIER(1, "承运商"),
    SUPPLIER(2, "供货商"),
    CORRESPONDENCE_UNITS(3, "供货商"),
    COLLEAGUE(4, "单位同事");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(ScheduleSourceEnum.values()).map(ScheduleSourceEnum::getType).toList();
    private final int type;
    private final String typeName;


    /**
     * 校验枚举合法性
     *
     * @param type type
     * @return value 是否存在
     */
    public static Boolean checkValue(Integer type) {
        return STATUS_ENUM_VALUE_LIST.contains(type);
    }

}
