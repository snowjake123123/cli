package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 历史系统批次初始化只读投影。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationBatchInitializationSourceRecord {

    /**
     * 来源租户 ID。
     */
    private Long tenantId;
    /**
     * 来源组织 ID。
     */
    private Long orgId;

    /**
     * 来源表。
     */
    private String sourceTable;
    /**
     * 来源批次主键。
     */
    private Long sourcePrimaryKey;
    /**
     * 来源明细子键。
     */
    private String sourceSubKey;
    /**
     * 来源生效时间。
     */
    private LocalDateTime sourceEffectiveAt;
    /**
     * ERP 历史批次 ID。
     */
    private Long systemBatchId;
    /**
     * 历史批次号。
     */
    private String systemBatchNo;
    /**
     * 系统批次类型。
     */
    private Integer systemBatchType;
    /**
     * 产品 ID。
     */
    private Long pdId;
    /**
     * SKU ID。
     */
    private Long skuPdId;
    /**
     * 入库单据类型。
     */
    private Integer inboundBillType;
    /**
     * 入库单据 ID。
     */
    private Long inboundBillId;
    /**
     * 入库产品行 ID。
     */
    private Long inboundBillLineId;
    /**
     * 入库单号。
     */
    private String inboundBillCode;
    /**
     * 制单人。
     */
    private Long inboundBillCreatorId;
    /**
     * 批次业务日期。
     */
    private java.time.LocalDate inboundBusinessDate;
    /**
     * 日期来源。
     */
    private Integer dateSource;
    /**
     * FIFO 时间。
     */
    private LocalDateTime fifoReceivedAt;
    /**
     * 外部批次号。
     */
    private String externalBatchNo;
    /**
     * 旧 IBD 主键。
     */
    private Long inboundIbdId;
    /**
     * 批次来源数量。
     */
    private java.math.BigDecimal sourceQuantity;
    /**
     * 来源摘要。
     */
    private String recordDigest;
    /**
     * 回填证据。
     */
    private String backfillEvidence;
    /**
     * 批次判定。
     */
    private String batchDecision;
}

