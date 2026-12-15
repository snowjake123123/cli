package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 交货日期枚举
 *
 * @author heyangyang
 * @since 2023-10-08
 */
@Getter
@AllArgsConstructor
public enum BizOrderDeliveryDateTypeEnum {
    /**
     * 指定日期
     */
    SPECIFY_DATE(0, "指定日期"),
    /**
     * 预付款到帐
     */
    ADVANCE_PAYMENT_RECEIVED(1, "预付款到帐"),
    /**
     * 否尾款到账
     */
    FINAL_PAYMENT_RECEIVED(2, "尾款到账");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, BizOrderDeliveryDateTypeEnum> ENUM_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderDeliveryDateTypeEnum::getValue, Function.identity()));

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderDeliveryDateTypeEnum::getValue, BizOrderDeliveryDateTypeEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderDeliveryDateTypeEnum::getDesc, BizOrderDeliveryDateTypeEnum::getValue));

    /**
     * @param saleType 值
     * @return 名称
     */
    public static String getDescByValue(Integer saleType) {
        return KEY_MAP.getOrDefault(saleType, StringUtils.EMPTY);
    }

    /**
     * @param desc 值
     * @return 名称
     */
    public static Integer getValueByDesc(String desc) {
        return VALUE_MAP.get(desc);
    }

    /**
     * 按值获取枚举
     *
     * @param value 值
     * @return 枚举
     */
    public static BizOrderDeliveryDateTypeEnum getByValue(Integer value) {
        return ENUM_MAP.get(value);
    }
}
