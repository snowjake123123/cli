package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 系统参数类型枚举
 *
 * @author kimi
 * @since 2023-10-31
 **/
@Getter
@AllArgsConstructor
public enum SysParamValueTypeEnum {
    BOOLEAN(0, "布尔型", null),
    STRING(1, "字符串", null),
    NUMBER(2, "整数型", null),
    FLOAT(3, "浮点型", null),
    HOUR_MIN(4, "时分型", "HH:mm"),
    PERCENTAGE(5, "百分比", ""),
    BOOLEAN_SWITCH(6, "布尔型:左右滑小开关", ""),
    BIGDECIMAL(7, "小数型", null),
    RADIO(8, "单选型", null),
    DROPLIST(9, "下拉选项", null),
    CHECKBOX(10, "多选型", null);
    private final Integer type;
    private final String desc;
    private final String pattern;

    private static final Map<Integer, SysParamValueTypeEnum> TYPE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(SysParamValueTypeEnum::getType, Function.identity()));

    public static SysParamValueTypeEnum getEnumByType(Integer type) {
        return TYPE_MAP.getOrDefault(type, null);
    }
}
