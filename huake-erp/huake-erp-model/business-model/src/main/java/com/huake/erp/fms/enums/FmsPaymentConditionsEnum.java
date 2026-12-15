package com.huake.erp.fms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 付款条件枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-31
 */
@Getter
@AllArgsConstructor
public enum FmsPaymentConditionsEnum {

    /**
     * 付款条件
     */
    MAKE_TO_ORDER(0, "按订单"),
    APPOINTED_DAY(1, "指定日期"),
    MAKE_TO_PAYMENT_DAY(2, "按账期");


    private final Integer val;

    private final String desc;

}
