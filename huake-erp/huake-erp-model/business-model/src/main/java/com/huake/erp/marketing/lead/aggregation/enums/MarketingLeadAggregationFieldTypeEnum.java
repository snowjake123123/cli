package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合官网字段类型枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationFieldTypeEnum {

    TEXT("text", "文本"),
    TEL("tel", "电话"),
    EMAIL("email", "邮箱"),
    TEXTAREA("textarea", "多行文本");

    private final String code;
    private final String desc;

    public static MarketingLeadAggregationFieldTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (MarketingLeadAggregationFieldTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }
}
