package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 退税方式枚举类
 *
 * @author heyangyang
 * @since 2023-10-08
 */
@Getter
@AllArgsConstructor
public enum BizOrderTaxRefundMethodEnum {

    /**
     * 商贸
     */
    COMMERCE_AND_TRADE(0, "商贸"),
    /**
     * 生产
     */
    PRODUCTION(1, "生产"),
    /**
     * 不退税
     */
    NO_TAX_REFUND(2, "不退税");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderTaxRefundMethodEnum::getValue, BizOrderTaxRefundMethodEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderTaxRefundMethodEnum::getDesc, BizOrderTaxRefundMethodEnum::getValue));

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
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }
}
