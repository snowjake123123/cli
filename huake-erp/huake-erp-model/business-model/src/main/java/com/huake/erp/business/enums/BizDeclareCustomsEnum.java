package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 是否报关枚举
 *
 * @author xiaokang
 * @since 2025-03-31
 */
@Getter
@AllArgsConstructor
public enum BizDeclareCustomsEnum {

    // 是否报关 0 否 1 是 2 空
    NO(0, "否"),
    YES(1, "是"),
    EMPTY(2, "空");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizDeclareCustomsEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizDeclareCustomsEnum::getValue, Function.identity()));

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
    public static BizDeclareCustomsEnum getEnumByValue(Integer value) {
        return KEY_MAP.get(value);
    }

}
