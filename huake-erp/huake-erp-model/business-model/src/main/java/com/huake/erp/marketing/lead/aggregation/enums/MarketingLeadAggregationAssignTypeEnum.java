package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合分配类型枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationAssignTypeEnum {

    USER(1, "分管人"),
    DEPT(2, "部门");

    private final Integer code;
    private final String desc;
}
