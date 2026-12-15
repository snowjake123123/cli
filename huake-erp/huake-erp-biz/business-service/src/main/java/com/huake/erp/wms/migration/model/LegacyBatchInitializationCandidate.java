package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 历史系统批次初始化候选。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Getter
@Setter
public class LegacyBatchInitializationCandidate {

    /**
     * 旧入库记录 ID。
     */
    private Long ibdId;
    /**
     * 旧库存 ID。
     */
    private Long invId;
    /**
     * 入库单据类型。
     */
    private Integer billType;
    /**
     * 入库单据 ID。
     */
    private Long billId;
    /**
     * 入库单据产品行 ID。
     */
    private Long billLineId;
    /**
     * 入库单号快照。
     */
    private String billCode;
    /**
     * 入库制单人快照。
     */
    private Long billCreatorId;
    /**
     * 产品 ID。
     */
    private Long pdId;
    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;
    /**
     * 仓库 ID。
     */
    private Long warehouseId;
    /**
     * 仓位 ID。
     */
    private Long positionId;
    /**
     * 仓库库存类别。
     */
    private Integer warehouseType;
    /**
     * 原入库数量。
     */
    private BigDecimal sourceQuantity;
    /**
     * 切点剩余数量。
     */
    private BigDecimal remainingQuantity;
    /**
     * 原入库生效时间。
     */
    private LocalDateTime effectiveAt;
    /**
     * 批次业务日期。
     */
    private LocalDate businessDate;
    /**
     * 日期来源。
     */
    private Integer dateSource;
    /**
     * 旧专项库存标记。
     */
    private String saleOrderCode;
    /**
     * 系统批次类型。
     */
    private Integer systemBatchType;
    /**
     * 系统批次来源前缀。
     */
    private String sourcePrefix;
    /**
     * 业务产品目标表。
     */
    private String targetBatchTable;
    /**
     * 业务仓位目标表。
     */
    private String targetPositionTable;
    /**
     * 业务仓位目标主键。
     */
    private Long targetPositionRecordId;
    /**
     * 来源组织 ID。
     */
    private Long orgId;
    /**
     * 来源租户 ID。
     */
    private Long tenantId;
}

