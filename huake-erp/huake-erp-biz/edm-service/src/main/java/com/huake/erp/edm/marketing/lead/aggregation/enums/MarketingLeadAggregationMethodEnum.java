package com.huake.erp.edm.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合MQ方法枚举
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationMethodEnum {

    IMPORT_RECEIVE_LEAD("接收线索异步导入");

    private final String desc;

    public static MarketingLeadAggregationMethodEnum getByMethodName(String methodName) {
        if (methodName == null) {
            return null;
        }
        for (MarketingLeadAggregationMethodEnum item : values()) {
            if (item.name().equals(methodName)) {
                return item;
            }
        }
        return null;
    }
}
