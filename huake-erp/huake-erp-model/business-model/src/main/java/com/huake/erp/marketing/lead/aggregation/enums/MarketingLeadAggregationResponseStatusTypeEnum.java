package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合Webhook返回状态类型枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationResponseStatusTypeEnum {

    SUCCESS(1, "成功"),
    FAILED(2, "失败");

    private final Integer code;
    private final String desc;
}
