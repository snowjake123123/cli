package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资料类型
 *
 * @author rex
 */
@Getter
@AllArgsConstructor
public enum DataRelateTypeEnum {

    BASIC_DATA(0, "基础资料"),

    AUXILIARY_MATERIALS(1, "辅助资料"),

    UNIT_MEASUREMENT(2, "计量单位"),

    PRINT_TEMPLATE(3, "打印模版"),

    CODE_RULE_BILL(4, "编码规则");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(DataRelateTypeEnum.values()).map(DataRelateTypeEnum::getValue).toList();

    private static final Map<Integer, DataRelateTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(DataRelateTypeEnum::getValue, Function.identity()));
    private final int value;
    private final String desc;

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
    public static DataRelateTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }


}
