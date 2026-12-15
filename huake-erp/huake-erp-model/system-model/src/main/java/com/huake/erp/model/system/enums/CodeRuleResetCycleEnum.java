package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 编码规则重置周期枚举
 *
 * @author xiaokang
 * @since 2025-06-16
 */
@Getter
@AllArgsConstructor
public enum CodeRuleResetCycleEnum {


    EVERY_DAY(1, "每天"),

    EVERY_WEEK(2, "每周"),

    EVERY_MOUTH(3, "每月"),

    EVERY_QUARTER(4, "每季度"),

    EVERY_YEAR(5, "每年"),

    NONE(6, "不重置");

    private static final Map<Integer, CodeRuleResetCycleEnum> VALUE_MAP = Arrays.stream(values()).collect(Collectors.toMap(CodeRuleResetCycleEnum::getResetCycle, Function.identity()));

    public static CodeRuleResetCycleEnum getEnumByValue(Integer value) {
        return VALUE_MAP.get(value);
    }

    private final Integer resetCycle;

    private final String datePattern;

}
