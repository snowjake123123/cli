package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 拣配状态
 *
 * @author heyangyang
 * @since 2023-03-09
 */
@Getter
@AllArgsConstructor
public enum BizPackingStatusEnum {

    UN_COMPLETED(1, "未拣配"),
    COMPLETED(2, "已拣配"),
    NEED_NOT(3, "无需拣配");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizPackingStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizPackingStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
