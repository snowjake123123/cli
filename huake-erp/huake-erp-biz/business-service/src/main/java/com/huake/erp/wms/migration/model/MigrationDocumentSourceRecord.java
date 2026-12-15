package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 旧库存关联单据只读投影。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationDocumentSourceRecord {

    /**
     * 来源租户 ID。
     */
    private Long tenantId;

    /**
     * 来源组织 ID。
     */
    private Long orgId;

    /**
     * 来源聚合记录主键。
     */
    private Long sourceId;

    /**
     * 来源产品行主键。
     */
    private Long sourceLineId;

    /**
     * 来源产品 ID。
     */
    private Long pdId;

    /**
     * 来源关联关系主键。
     */
    private Long relationId;
    /**
     * 来源单据类型。
     */
    private Integer orderType;
    /**
     * 来源单据主键。
     */
    private Long orderId;
    /**
     * 来源单据编号。
     */
    private String orderCode;
    /**
     * 来源单据制单人 ID（旧库无制单人事实时为空）。
     */
    private Long orderCreatorId;
    /**
     * 下游入库单聚合证据（格式：type|id|code|creator|receivedQty，多单以 ;; 分隔；查询失败为空）。
     */
    private String downstreamInboundBills;
    /**
     * 关联 IBD 主键。
     */
    private Long ibdId;
    /**
     * 库存主键。
     */
    private Long invId;
    /**
     * SKU 主键。
     */
    private Long skuPdId;
    /**
     * 仓库主键。
     */
    private Long warehouseId;
    /**
     * 仓位主键。
     */
    private Long positionId;
    /**
     * 来源仓库类型。
     */
    private Integer warehouseType;
    /**
     * 可证实的实际实收数量。
     */
    private BigDecimal receivedQuantity;

    /**
     * 所有关联 IBD 的原始实收数量，包含后续已冲回的实收。
     */
    private BigDecimal grossReceivedQuantity;

    /**
     * 在途阶段可用于冲销的实收数量，最大不超过形成在途数量。
     */
    private BigDecimal inTransitOffsetQuantity;
    /**
     * 来源生效时间。
     */
    private LocalDateTime effectiveAt;
    /**
     * 旧记录状态。
     */
    private Integer recordStatus;

    /**
     * 来源单据当前状态。
     */
    private Integer sourceStatus;

    /**
     * 关闭、作废或最终关闭节点的历史生效时间。
     */
    private LocalDateTime releaseAt;

    /**
     * 当前单据产品数量。
     */
    private BigDecimal currentQuantity;

    /**
     * 形成在途数量。
     */
    private BigDecimal formedQuantity;

    /**
     * 当前剩余在途数量。
     */
    private BigDecimal remainingQuantity;

    /**
     * 已生成下游入库单数量。
     */
    private Long downstreamInboundCount;

    /**
     * 下游入库单状态摘要。
     */
    private String downstreamInboundStatus;

    /**
     * 在途形成事件稳定键。
     */
    private String formationEventKey;

    /**
     * 关闭或作废时的剩余释放规则。
     */
    private String closeReleaseRule;

    /**
     * 货权归属类型：0公共，1专项。
     */
    private Integer ownershipType;

    /**
     * 备货方式。
     */
    private Integer stockUpType;

    /**
     * 货权供货来源。
     */
    private String supplySource;

    /**
     * 货权关联订单类型。
     */
    private Integer ownerOrderType;

    /**
     * 货权关联订单 ID。
     */
    private Long ownerOrderId;

    /**
     * 货权关联订单产品行 ID。
     */
    private Long ownerOrderLineId;

    /**
     * 货权关联订单编号。
     */
    private String ownerOrderCode;

    /**
     * 货权来源数量。
     */
    private BigDecimal sourceQuantity;

    /**
     * 货权切点剩余数量。
     */
    private BigDecimal remainingSourceQuantity;

    /**
     * 来源 legacy 批次明细对应的系统批次 ID。
     */
    private Long systemBatchId;
}

