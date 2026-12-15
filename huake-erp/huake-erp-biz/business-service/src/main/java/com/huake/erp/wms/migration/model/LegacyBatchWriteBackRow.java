package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 历史系统批次回填目标行。
 *
 * <p>该对象只由初始化明细和已生成的系统批次头组成，用于按业务产品或仓位主键定点回填，
 * 不参与业务大表关联扫描。</p>
 *
 * @author kimi0614
 * @since 2026-09-03
 */
@Getter
@Setter
public class LegacyBatchWriteBackRow {

    /**
     * 初始化明细 ID。
     */
    private Long detailId;

    /**
     * 业务产品行主键。
     */
    private Long targetBatchRecordId;

    /**
     * 业务仓位行主键；没有仓位行时为空。
     */
    private Long targetPositionRecordId;

    /**
     * 目标数据所属租户。
     */
    private Long tenantId;

    /**
     * 回填的系统批次号。
     */
    private String systemBatchNo;

    /**
     * 回填的系统批次类型。
     */
    private Integer systemBatchType;
}
