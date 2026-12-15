package com.huake.erp.fms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 其他收款单/其他付款单 单据状态
 *
 * @author heyangyang
 * @since 2023-07-20
 */
@Getter
@AllArgsConstructor
public enum FmsOtherPaymentReceiptStatusEnum {

    UN_COMPLETED(1, "未完成"),
    COMPLETED(2, "已完成");

    private final Integer status;
    private final String name;

}
