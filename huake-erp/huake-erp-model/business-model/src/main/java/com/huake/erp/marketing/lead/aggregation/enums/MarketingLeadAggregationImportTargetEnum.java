package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合导入至枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationImportTargetEnum {

    PRIVATE_CLUE(1, "私海线索", MarketingLeadAggregationBusinessTypeEnum.CLUE.getCode()),
    PUBLIC_CLUE(2, "公海线索", MarketingLeadAggregationBusinessTypeEnum.CLUE.getCode()),
    PRIVATE_CUSTOMER(3, "私海客户", MarketingLeadAggregationBusinessTypeEnum.CUSTOMER.getCode()),
    PUBLIC_CUSTOMER(4, "公海客户", MarketingLeadAggregationBusinessTypeEnum.CUSTOMER.getCode());

    private final Integer code;
    private final String desc;
    /**
     * 业务类型：1线索 2客户。
     */
    private final Integer businessType;

    public static MarketingLeadAggregationImportTargetEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MarketingLeadAggregationImportTargetEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }
}
