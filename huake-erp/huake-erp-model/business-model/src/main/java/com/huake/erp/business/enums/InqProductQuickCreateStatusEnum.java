package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 采购询价快捷建档返回状态。
 *
 * @author kimi0614
 * @since 2026-10-29
 */
@Getter
@AllArgsConstructor
public enum InqProductQuickCreateStatusEnum {

    /**
     * 建档成功。
     */
    SUCCESS(1),
    /**
     * 当前询价单内存在重复产品。
     */
    DUPLICATE_IN_INQUIRY(2),
    /**
     * 产品档案内存在疑似重复产品。
     */
    POSSIBLE_ARCHIVE_DUPLICATE(3);

    /**
     * 接口返回值。
     */
    private final Integer value;
}
