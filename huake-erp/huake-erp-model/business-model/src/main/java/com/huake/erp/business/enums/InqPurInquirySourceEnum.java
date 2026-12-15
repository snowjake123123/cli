package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 采购询价单来源。
 *
 * @author kimi0614
 * @since 2026-10-28
 */
@Getter
@AllArgsConstructor
public enum InqPurInquirySourceEnum {

    /**
     * 销售询价单生成。
     */
    SALES_GENERATED(1),
    /**
     * 历史数据迁移生成。
     */
    MIGRATED(2),
    /**
     * 用户手动新增。
     */
    MANUAL(3);

    /**
     * 数据库存储值。
     */
    private final Integer value;
}
