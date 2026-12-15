package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收款状态
 *
 * @author jiangzc
 * @since 2024-03-30
 */
@Getter
@AllArgsConstructor
public enum BizShipmentStatusEnum {

    UN_SHIPMENT(0, "未出库"),
    PART_SHIPMENT(1, "部分出库"),
    ALL_SHIPMENT(2, "已出库");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizShipmentStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizShipmentStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
