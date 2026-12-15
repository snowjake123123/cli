package com.huake.erp.report.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 销售报价分析表排序字段枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-14
 */
@Getter
@AllArgsConstructor
public enum BizSalesQuotationAnalysisSortFieldEnum {

    ORDER_NUMBER(1, "单据数量"),
    CUSTOMER_NUMBER(2, "客户数量"),
    COUNTRY_NUMBER(3, "国家数量"),
    QUOTATION_CONVERSION_RATE(4, "报价转化率"),
    QUOTATION_TOTAL(5, "报价总额"),
    ACTUAL_DEAL_TOTAL(6, "实际成交额");

    private final Integer val;

    private final String fieldName;

    public static BizSalesQuotationAnalysisSortFieldEnum getEnumByValue(Integer value) {
        for (BizSalesQuotationAnalysisSortFieldEnum item : values()) {
            if (item.val.equals(value)) {
                return item;
            }
        }
        return ORDER_NUMBER;
    }

}
