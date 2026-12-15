package com.huake.erp.wms.util;

/**
 * 批次维度一致性校验结果。
 *
 * @author 杨海生
 * @since 2026-08-11
 */
public enum WmsBatchDimensionResult {

    /**
     * 口径一致，通过。
     */
    PASS,

    /**
     * 批次参数已关闭，但明细包含批次数据。
     */
    BATCH_DISABLED_WITH_BATCH_DATA,

    /**
     * 批次参数已开启，但明细缺少批次数据。
     */
    BATCH_ENABLED_WITHOUT_BATCH_DATA
}
