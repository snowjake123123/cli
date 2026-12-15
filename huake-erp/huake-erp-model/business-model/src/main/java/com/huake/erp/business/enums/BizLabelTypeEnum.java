package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum BizLabelTypeEnum {

    ORDER_LABEL(1, "订单标签"),
    PRODUCT_LABEL(2, "产品标签");

    private static final Map<Integer, BizLabelTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizLabelTypeEnum::getType, Function.identity()));
    /**
     * 单据状态
     */
    private final Integer type;
    /**
     * 状态描述
     */
    private final String desc;

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
