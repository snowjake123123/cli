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
public enum EnableDisableEnumV2 {
    /*
     *启用
     */
    ENABLE(1, "启用", Boolean.TRUE),
    /*
     *禁用
     */
    DISABLE(0, "禁用", Boolean.FALSE);

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(EnableDisableEnumV2.values()).map(EnableDisableEnumV2::getValue).toList();

    private static final Map<Integer, EnableDisableEnumV2> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EnableDisableEnumV2::getValue, Function.identity()));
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
     * @return #{@link EnableDisableEnumV2}
     */
    public static EnableDisableEnumV2 parseValue(Integer key) {
        return KEY_MAP.get(key);
    }


    public static String getDesc(Integer key) {
        EnableDisableEnumV2 enableDisableEnumV2 = KEY_MAP.get(key);
        if (enableDisableEnumV2 != null) {
            return enableDisableEnumV2.getDescription();
        }
        return null;
    }

}
