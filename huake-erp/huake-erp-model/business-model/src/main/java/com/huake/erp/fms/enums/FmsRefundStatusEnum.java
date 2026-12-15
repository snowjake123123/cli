package com.huake.erp.fms.enums;

import lombok.Getter;

/**
 * 退款状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-28
 */
@Getter
public enum FmsRefundStatusEnum {

    /**
     * 退款状态
     */
    REFUNDED(1, "已退款"),
    PARTIAL_REFUND(2, "部分退款"),
    NO_REFUND(3, "未退款");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    FmsRefundStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
