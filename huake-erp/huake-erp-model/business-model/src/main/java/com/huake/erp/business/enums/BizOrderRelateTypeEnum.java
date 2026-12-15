package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单关系类型
 *
 * @author heyangyang
 * @since 2023-03-09
 */
@Getter
@AllArgsConstructor
public enum BizOrderRelateTypeEnum {

    NORMAL(0, "普通单"),
    MERGE(1, "合并单");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, BizOrderRelateTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderRelateTypeEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
