package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单作废审核结果
 *
 * @author xiaokang
 * @since 2024-11-16
 */
@Getter
@AllArgsConstructor
public enum BizCancelApprovalResultEnum {

    UN_APPROVAL(0, "待处理"),
    AGREE(1, "同意"),
    REJECT(2, "拒绝");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, BizCancelApprovalResultEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizCancelApprovalResultEnum::getValue, Function.identity()));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.get(value).getDesc();
    }
}
