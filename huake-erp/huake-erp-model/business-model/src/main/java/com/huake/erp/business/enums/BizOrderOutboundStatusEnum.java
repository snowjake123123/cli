package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单出库状态
 *
 * @author 杨海生
 * @since 2026-04-23
 */
@Getter
@AllArgsConstructor
public enum BizOrderOutboundStatusEnum {

    UN_OUTBOUND(0, "未出库"),
    PART_OUTBOUND(1, "部分出库"),
    ALL_OUTBOUND(2, "已出库");

    /**
     * 状态值
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizOrderOutboundStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizOrderOutboundStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
