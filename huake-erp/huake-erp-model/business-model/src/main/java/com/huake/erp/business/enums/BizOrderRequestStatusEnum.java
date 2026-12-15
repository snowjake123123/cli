package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购订单生成状态枚举
 *
 * @author xiaokang
 * @since 2026-03-09
 */
@Getter
@AllArgsConstructor
public enum BizOrderRequestStatusEnum {

    // 申请单状态 1未生成，2部分生成，3已生成
    UNGENERATED(1, "未生成"),
    PARTIALLY_GENERATED(2, "部分生成"),
    GENERATED(3, "已生成");

    private final Integer value;

    private final String desc;

    private static final Map<Integer, BizOrderRequestStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderRequestStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
