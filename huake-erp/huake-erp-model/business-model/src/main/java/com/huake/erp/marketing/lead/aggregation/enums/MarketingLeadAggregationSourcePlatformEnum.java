package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合来源平台枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationSourcePlatformEnum {

    FEIYU_CRM(1, "飞鱼CRM", "feiyu"),
    DOUYIN_LAIKE(2, "抖音来客", null),
    BAIDU_MARKETING(3, "百度营销", "baiduaff"),
    TENCENT_ADS(4, "腾讯广告", "qq"),
    WEBSITE(5, "官网", "website");

    private final Integer code;
    private final String desc;
    private final String platformCode;

    public static MarketingLeadAggregationSourcePlatformEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MarketingLeadAggregationSourcePlatformEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static MarketingLeadAggregationSourcePlatformEnum getByPlatformCode(String platformCode) {
        if (platformCode == null) {
            return null;
        }
        for (MarketingLeadAggregationSourcePlatformEnum item : values()) {
            if (platformCode.equals(item.getPlatformCode())) {
                return item;
            }
        }
        return null;
    }
}
