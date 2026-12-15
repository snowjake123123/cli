package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 旧库存入库来源根的最小查询模型。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
public class LegacyInboundSourceRecord {

    /**
     * 来源租户 ID。
     */
    private Long tenantId;

    /**
     * 来源组织 ID。
     */
    private Long orgId;

    /**
     * 旧入库记录 ID。
     */
    private Long ibdId;

    /**
     * 旧库存余额 ID。
     */
    private Long invId;

    /**
     * 旧关联订单记录 ID。
     */
    private Long relationId;

    /**
     * 关联单据类型。
     */
    private Integer billType;

    /**
     * 关联单据 ID。
     */
    private Long billId;

    /**
     * 关联单据编号。
     */
    private String billCode;

    /**
     * 关联单据制单人 ID。
     */
    private Long billCreatorId;

    /**
     * 入库数量。
     */
    private BigDecimal operateCount;

    /**
     * 入库生效时间。
     */
    private LocalDateTime operateTime;

    /**
     * 入库记录状态。
     */
    private Integer recordStatus;

    /**
     * 冲回时间。
     */
    private LocalDateTime rushBackTime;

    /**
     * 库存仓库 ID。
     */
    private Long warehouseId;

    /**
     * 库存仓位 ID。
     */
    private Long positionId;

    /**
     * SKU ID。
     */
    private Long skuPdId;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * 仓库类型。
     */
    private Integer warehouseType;

    /**
     * 入库单产品行 ID，来自历史批次明细。
     */
    private Long inboundBillLineId;

    /**
     * 历史系统批次 ID。
     */
    private Long systemBatchId;

    /**
     * 原销售主体类型，内销或外销；非销售退货来源为空。
     */
    private Integer saleType;

    /**
     * 原销售主体 ID；售后退货已还原为原销售订单 ID。
     */
    private Long saleId;

    /**
     * 历史系统批次号。
     */
    private String systemBatchNo;

    /**
     * 入库来源成本单价。
     */
    private BigDecimal unitPrice;

    /**
     * 入库来源成本金额。
     */
    private BigDecimal cost;

    /**
     * 旧 IBD 货权标记原值。
     */
    private String saleOrderCode;

    /**
     * 切点剩余库存。
     */
    private BigDecimal remnantInvCount;

    /**
     * 切点剩余可用库存。
     */
    private BigDecimal remnantAvlCount;

    /**
     * 关联库存最后一次期初调价的操作人。
     */
    private Long costModifiedBy;

    /**
     * 关联库存最后一次期初调价时间。
     */
    private LocalDateTime costModifiedAt;

    /**
     * 期初调价前的单据成本金额。
     */
    private BigDecimal documentCostAmount;

    /**
     * 源头单据类型编码，即旧库关系链回溯到的链头单据；无法回溯时为空。
     */
    private Integer originSourceBillType;

    /**
     * 源头单据 ID，即链头单据主键；无法回溯时为空。
     */
    private Long originSourceBillId;

    /**
     * 源头单据编号快照；无法回溯时为空。
     */
    private String originSourceBillCode;

    /**
     * 源头单据制单人 ID 快照；旧库无制单人事实或无法回溯时为空。
     */
    private Long originSourceBillCreatorId;
}

