package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERP 历史批次来源明细批量写入行。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Getter
@Setter
public class LegacyBatchDetailWriteRow {
    /**
     * 雪花主键。
     */
    private Long id;
    /**
     * 初始化编号。
     */
    private String initializationNo;
    /**
     * 历史系统批次 ID。
     */
    private Long legacySystemBatchId;
    /**
     * 旧入库记录 ID。
     */
    private Long oldIbdId;
    /**
     * 旧库存 ID。
     */
    private Long oldInvId;
    /**
     * 产品行 ID。
     */
    private Long sourceLineId;
    /**
     * 同一旧入库按原出库和系统批次拆分后的稳定子键。
     */
    private String sourceSubKey;
    /**
     * 产品 ID。
     */
    private Long pdId;
    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;
    /**
     * 仓库类型。
     */
    private Integer warehouseType;
    /**
     * 仓库 ID。
     */
    private Long warehouseId;
    /**
     * 仓位 ID。
     */
    private Long positionId;
    /**
     * 来源数量。
     */
    private BigDecimal sourceQuantity;
    /**
     * 剩余数量。
     */
    private BigDecimal remainingQuantity;
    /**
     * 来源生效时间。
     */
    private LocalDateTime sourceEffectiveAt;
    /**
     * 旧专项标记。
     */
    private String legacySaleOrderCode;
    /**
     * 归属类型。
     */
    private Integer ownershipType;
    /**
     * 产品目标表。
     */
    private String targetBatchTable;
    /**
     * 产品目标 ID。
     */
    private Long targetBatchRecordId;
    /**
     * 仓位目标表。
     */
    private String targetPositionTable;
    /**
     * 仓位目标 ID。
     */
    private Long targetPositionRecordId;
    /**
     * 来源摘要。
     */
    private String sourceDigest;
    /**
     * 操作人。
     */
    private Long operatorId;
    /**
     * 组织 ID。
     */
    private Long orgId;
    /**
     * 租户 ID。
     */
    private Long tenantId;
}

