package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ERP 历史系统批次批量写入行。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Getter
@Setter
public class LegacySystemBatchWriteRow {
    /**
     * 雪花主键。
     */
    private Long id;
    /**
     * 初始化编号。
     */
    private String initializationNo;
    /**
     * 来源稳定键摘要。
     */
    private String sourceKey;
    /**
     * 系统批次号。
     */
    private String systemBatchNo;
    /**
     * 系统批次类型。
     */
    private Integer systemBatchType;
    /**
     * 来源前缀。
     */
    private String sourcePrefix;
    /**
     * 产品 ID。
     */
    private Long pdId;
    /**
     * SKU 产品 ID。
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
     * 入库制单人。
     */
    private Long inboundBillCreatorId;
    /**
     * 批次业务日期。
     */
    private LocalDate inboundBusinessDate;
    /**
     * 日期来源。
     */
    private Integer dateSource;
    /**
     * FIFO 入库时间。
     */
    private LocalDateTime fifoReceivedAt;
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

