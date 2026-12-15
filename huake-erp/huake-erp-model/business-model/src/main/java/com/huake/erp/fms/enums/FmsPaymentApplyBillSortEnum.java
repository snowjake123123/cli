package com.huake.erp.fms.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 付款申请单排序字段枚举
 */
@Getter
@AllArgsConstructor
public enum FmsPaymentApplyBillSortEnum {
    // 期待付款日期
    EXPECT_DATE(1, "fpabb.expect_date", "expectDate"),
    // 单据日期
    BILL_DATE(2, "fpabb.bill_date", "billDate"),
    // 申请总额
    TOTAL_AMOUNT(3, "fpabb.total_amount", "totalAmount"),
    // 实际付款总额
    PAYMENT_TIME(4, "fpbb.payment_time", "paymentTime");

    private final Integer value;
    private final String originalField;
    private final String humpField;

    public static String getHumpField(Integer value) {
        for (FmsPaymentApplyBillSortEnum item : FmsPaymentApplyBillSortEnum.values()) {
            if (item.getValue().equals(value)) {
                return item.getHumpField();
            }
        }
        return null;
    }

    public static String getOriginalField(Integer value) {
        if (Objects.isNull(value)) {
            return null;
        }
        for (FmsPaymentApplyBillSortEnum item : FmsPaymentApplyBillSortEnum.values()) {
            if (item.getValue().equals(value)) {
                return item.getOriginalField();
            }
        }
        return null;
    }

}
