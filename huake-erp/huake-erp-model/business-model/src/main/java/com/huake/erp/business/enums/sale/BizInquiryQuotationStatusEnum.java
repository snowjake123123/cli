package com.huake.erp.business.enums.sale;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 销售询价单 报价状态
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-09
 */
@Getter
@AllArgsConstructor
public enum BizInquiryQuotationStatusEnum {

    EMPTY(-99, "空"),
    NO_QUOTATION(0, "未报价"),
    PARTIAL_QUOTATION(1, "部分报价"),
    ALL_QUOTATION(2, "已报价");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

}
