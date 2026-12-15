package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 启用、禁用
 *
 * @author xiaokang
 * @since 2022-11-07
 */
@Getter
@AllArgsConstructor
public enum EnableDisableEnum {
    /*
     *启用
     */
    ENABLE(0, "启用", Boolean.TRUE),
    /*
     *禁用
     */
    DISABLE(1, "禁用", Boolean.FALSE);

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(EnableDisableEnum.values()).map(EnableDisableEnum::getValue).toList();

    private static final Map<Integer, EnableDisableEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EnableDisableEnum::getValue, Function.identity()));
    private final int value;
    private final String description;
    private final Boolean flag;


    /**
     * 检查枚举合法性
     *
     * @param value 值
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * 获得EnableDisableEnum
     *
     * @return #{@link EnableDisableEnum}
     */
    public static EnableDisableEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    public static String getDesc(Integer key) {
        EnableDisableEnum enableDisableEnum = KEY_MAP.get(key);
        if (enableDisableEnum != null) {
            return enableDisableEnum.getDescription();
        }
        return null;
    }

}
