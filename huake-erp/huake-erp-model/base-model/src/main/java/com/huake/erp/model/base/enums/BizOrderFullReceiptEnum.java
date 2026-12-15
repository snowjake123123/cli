package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 收款类型枚举
 *
 * @author xiaokang
 * @since 2025-03-15
 */
@Getter
@AllArgsConstructor
public enum BizOrderFullReceiptEnum {

    ALL(1, "全款"),

    NO(2, "非全款");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderFullReceiptEnum::getValue, BizOrderFullReceiptEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderFullReceiptEnum::getDesc, BizOrderFullReceiptEnum::getValue));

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
