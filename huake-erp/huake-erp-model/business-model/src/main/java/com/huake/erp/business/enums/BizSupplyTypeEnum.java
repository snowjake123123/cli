package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 供货类型枚举
 *
 * @author xiaokang
 * @since 2025-04-01
 */
@Getter
@AllArgsConstructor
public enum BizSupplyTypeEnum {

    PURCHASE_ORDER(3, "采购"),
    PRODUCTION_ORDER(7, "生产"),
    INVENTORY_ORDER(69, "库存");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizSupplyTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizSupplyTypeEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static BizSupplyTypeEnum getEnumByValue(Integer value) {
        return KEY_MAP.get(value);
    }

}
