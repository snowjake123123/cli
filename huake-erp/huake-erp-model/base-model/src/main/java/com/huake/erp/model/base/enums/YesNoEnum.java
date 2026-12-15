package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 是否枚举（Integer 0/1）
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@AllArgsConstructor
public enum YesNoEnum {

    /**
     * 否
     */
    NO(0, "否"),
    /**
     * 是
     */
    YES(1, "是");

    private final Integer value;
    private final String desc;

    private static final Map<Integer, YesNoEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(YesNoEnum::getValue, e -> e));

    /**
     * 根据值获取枚举
     *
     * @param value 值
     * @return 枚举，不存在返回 null
     */
    public static YesNoEnum parseValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取描述
     *
     * @param value 值
     * @return 描述
     */
    public static String getDescByValue(Integer value) {
        YesNoEnum e = KEY_MAP.get(value);
        return e == null ? null : e.getDesc();
    }
}
