package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2022-11-22
 */
@Getter
@AllArgsConstructor
public enum CodeRuleTypeEnum {


    CONSTANT(1, "常量"),

    DATE(2, "日期"),

    SERIAL(3, "流水号"),

    TIME_FINGER(4, "时间指纹"),

    BUSINESS_ENTROPY(5, "业务熵值");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(CodeRuleTypeEnum.values()).map(CodeRuleTypeEnum::getValue).toList();


    private static final Map<Integer, CodeRuleTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(CodeRuleTypeEnum::getValue,
                    Function.identity()));

    private final Integer value;
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return boolean
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    public static CodeRuleTypeEnum getEnumByValue(Integer value) {
        return VALUE_MAP.get(value);
    }

}
