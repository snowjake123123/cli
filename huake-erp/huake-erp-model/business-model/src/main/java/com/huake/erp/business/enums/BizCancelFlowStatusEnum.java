package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单作废流程状态结果
 *
 * @author xiaokang
 * @since 2024-11-16
 */
@Getter
@AllArgsConstructor
public enum BizCancelFlowStatusEnum {

    IN_PROGRESS(0, "进行中"),
    COMPLETED(1, "已完成"),
    EXCEPTION_OVER(2, "异常终止");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizCancelFlowStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizCancelFlowStatusEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
