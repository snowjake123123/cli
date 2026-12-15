package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 新续类型(1：新客新签  2：老客新签  3.老客复购)
 *
 * @author zhangfan
 * @since 2024-05-09
 */
@Getter
@AllArgsConstructor
public enum BizOrderProductEnum {

    NEW_CUSTOM_NEW_PRODUCT(1, "新客新签"),
    OLD_CUSTOM_NEW_PRODUCT(2, "老客新签"),
    OLD_CUSTOM_OLD_PRODUCT(3, "老客复购");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizOrderProductEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizOrderProductEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
