package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 从 WMS 实际收发响应标准化得到的成本事实。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostActualFact {

    /** WMS 返回的稳定成本事实键。 */
    private String costFactKey;

    /** 首次库存写操作号。 */
    private String operationId;

    /** WMS 库存动作类型。 */
    private Integer actionType;

    /** 入库类别，出库事实为 0。 */
    private Integer receiptCategory;

    /** WMS 权威明细序号。 */
    private Integer lineSeq;

    /** 来源单据产品行 ID。 */
    private Long sourceLineId;

    /** 执行单据产品行 ID。 */
    private Long executionLineId;

    /** 产品 ID。 */
    private Long pdId;

    /** SKU 产品 ID。 */
    private Long skuPdId;

    /** 库存类型。 */
    private Integer warehouseType;

    /**
     * 实际出库仓库 ID。
     */
    private Long warehouseId;

    /**
     * 实际出库仓位 ID。
     */
    private Long positionId;

    /** 成本范围: 0 公共库存 1 订单专项库存。 */
    private Integer costScopeType;

    /** 关联订单类型。 */
    private Integer relatedOrderType;

    /** 关联订单 ID。 */
    private Long relatedOrderId;

    /** 关联订单产品行 ID。 */
    private Long relatedOrderLineId;

    /** 实际收发数量，统一保存正数。 */
    private BigDecimal quantity;

    /** WMS 库存变动 ID。 */
    private Long movementId;

    /** WMS 库存变动明细 ID。 */
    private Long movementDetailId;

    /** WMS 入库实收明细 ID。 */
    private Long inboundReceiptDetailId;

    /** WMS 实际出库库存明细 ID。 */
    private Long outboundInventoryDetailId;

    /** 实际绑定的原入库库存变动 ID。 */
    private Long sourceInboundMovementId;

    /** 实际绑定的原入库库存变动明细 ID。 */
    private Long sourceInboundMovementDetailId;

    /** 退货或退料关联的原实际出库库存明细 ID。 */
    private Long originalOutboundInventoryDetailId;

    /** 冲销关联的原库存变动 ID。 */
    private Long originalMovementId;

    /** 冲销关联的原库存变动明细 ID。 */
    private Long originalMovementDetailId;

    /** 系统批次号快照。 */
    private String systemBatchNo;

    /** 系统批次来源类型。 */
    private Integer systemBatchType;

    /** 外部批次号快照。 */
    private String externalBatchNo;

    /** WMS 库存业务生效时间。 */
    private LocalDateTime effectiveAt;

    /** WMS 库存事实落库时间。 */
    private LocalDateTime recordedAt;

    /** 入库单据类型。 */
    private Integer inboundBillType;

    /** 入库单据 ID。 */
    private Long inboundBillId;

    /** 入库单据编号快照。 */
    private String inboundBillCode;

    /** 入库单据制单人 ID 快照。 */
    private Long inboundBillCreatorId;
}
