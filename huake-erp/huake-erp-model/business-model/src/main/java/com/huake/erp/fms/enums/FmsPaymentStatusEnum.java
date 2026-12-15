package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 付款状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-26
 */
@Getter
public enum FmsPaymentStatusEnum {

    /**
     * 已完成付款。
     */
    PAID(1, "已付款", "FmsPaymentStatusEnum.PAID"),
    /**
     * 已部分付款。
     */
    PARTIAL_PAYMENT(2, "部分付款", "FmsPaymentStatusEnum.PARTIAL_PAYMENT"),
    /**
     * 尚未付款。
     */
    UNPAID(3, "未付款", "FmsPaymentStatusEnum.UNPAID"),
    /**
     * 零金额采购订单无需付款。
     */
    NO_PAYMENT_REQUIRED(4, "无需付款", "FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    /**
     * 状态名称国际化资源键，中文描述保留原有返回语义。
     */
    private final String i18nKey;

    private static final Map<Integer, FmsPaymentStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsPaymentStatusEnum::getVal, Function.identity()));

    FmsPaymentStatusEnum(Integer val, String desc, String i18nKey) {
        this.val = val;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    /**
     * @param val 值
     * @return 名称
     */
    public static FmsPaymentStatusEnum getEnumByVal(Integer val) {
        return KEY_MAP.get(val);
    }

}
