package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合导入业务类型枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationBusinessTypeEnum {

    CLUE(1, "线索"),
    CUSTOMER(2, "客户");

    private final Integer code;
    private final String desc;
}
