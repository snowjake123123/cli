package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合接收失败原因枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationReceiveFailReasonEnum {

    WEBSITE_TOKEN_ERROR(1, "官网Token错误"),
    WEBHOOK_ID_NOT_EXIST(2, "Webhook ID不存在"),
    RATE_LIMIT_ERROR(3, "限流错误"),
    SYSTEM_ERROR(4, "系统错误"),
    WHITE_DOMAIN_ERROR(5, "白名单错误"),
    DOUYIN_TOKEN_ERROR(6, "抖音来客Token获取失败"),
    DOUYIN_API_ERROR(7, "抖音来客接口失败"),
    DECRYPT_ERROR(8, "字段解密失败"),
    PULL_CONFIG_ERROR(9, "拉取配置缺失");

    private final Integer code;
    private final String desc;
}
