package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 销售报价单排序字段枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-12
 */
@Getter
@AllArgsConstructor
public enum BizSaleQuotationSheetSortFieldEnum {
    /** 单据时间 */
    SHEET_TIME(1, "sheet_time"),
    /** 报价有效期 */
    QUOTATION_VALIDITY(2, "quotation_validity"),
    /** 创建时间 */
    CREATE_TIME(3, "create_time");


    private final Integer val;

    private final String code;

    public static String getCode(Integer val) {
        for (BizSaleQuotationSheetSortFieldEnum value : BizSaleQuotationSheetSortFieldEnum.values()) {
            if (value.val.equals(val)) {
                return value.code;
            }
        }
        return SHEET_TIME.getCode();
    }

}
