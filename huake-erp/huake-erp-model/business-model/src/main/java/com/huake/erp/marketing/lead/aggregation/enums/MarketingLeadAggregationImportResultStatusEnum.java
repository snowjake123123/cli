package com.huake.erp.marketing.lead.aggregation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合导入结果枚举
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationImportResultStatusEnum {

    PENDING(0, "待处理"),
    SUCCESS(1, "成功"),
    DUPLICATE(2, "重复"),
    ASSIGN_FAILED(3, "分配失败"),
    FAILED(4, "失败");

    private final Integer code;
    private final String desc;

    public static MarketingLeadAggregationImportResultStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MarketingLeadAggregationImportResultStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }
}
