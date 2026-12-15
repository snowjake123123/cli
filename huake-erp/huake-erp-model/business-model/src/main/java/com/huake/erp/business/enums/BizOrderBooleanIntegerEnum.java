package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 是否转换枚举(boolean)
 *
 * @author heyangyang
 * @since 2023-10-08
 */
@Getter
@AllArgsConstructor
public enum BizOrderBooleanIntegerEnum {

    /**
     * 是
     */
    COMMERCE_AND_TRADE(1, "是"),
    /**
     * 否
     */
    PRODUCTION(0, "否");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderBooleanIntegerEnum::getValue, BizOrderBooleanIntegerEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderBooleanIntegerEnum::getDesc, BizOrderBooleanIntegerEnum::getValue));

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
