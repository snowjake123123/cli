package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERP 成本池、成本层、期间和游标批量物化行。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationCostStateRow {

    /**
     * 主键（层/池 upsert 幂等键，源行扣减同 id 重写、拆分新建预生成）。
     */
    private Long id;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;

    /**
     * 仓库类型（1 标准仓、4 直发仓等）。
     */
    private Integer warehouseType;

    /**
     * 成本范围维度（0 公共、1 专项）。
     */
    private Integer costScopeType;

    /**
     * 关联订单类型（专项维度挂归属订单，公共维度为 0）。
     */
    private Integer relatedOrderType;

    /**
     * 关联订单 ID。
     */
    private Long relatedOrderId;

    /**
     * 关联订单产品行 ID。
     */
    private Long relatedOrderLineId;

    /**
     * 成本方法（双账口径：FIFO 与 MWAM 各一行）。
     */
    private Integer costMethod;

    /**
     * 结转数量（池为当前结转余量）。
     */
    private BigDecimal quantity;

    /**
     * 结转金额（池为当前结转余额）。
     */
    private BigDecimal amount;

    /**
     * 平均单位成本。
     */
    private BigDecimal averageUnitCost;

    /**
     * 币种。
     */
    private String currency;

    /**
     * 来源键（迁移成本回放操作号或修复标识，溯源用）。
     */
    private String sourceKey;

    /**
     * 系统批次号（空串表示无批次约束，可被任意批次归属匹配）。
     */
    private String systemBatchNo;

    /**
     * 来源 WMS 库存变动 ID（成本层溯源键）。
     */
    private Long movementId;

    /**
     * 来源 WMS 库存变动明细 ID（成本层溯源键）。
     */
    private Long movementDetailId;

    /**
     * 成本生效时间。
     */
    private LocalDateTime effectiveAt;

    /**
     * 会计期间。
     */
    private String accountingPeriod;

    /**
     * 期间状态。
     */
    private Integer periodStatus;

    /**
     * 默认入账标志。
     */
    private Integer defaultPostingFlag;

    /**
     * 成本层号（拆分新建行沿用源层号加拆分后缀）。
     */
    private String layerNo;

    /**
     * 原始数量（层建立量）。
     */
    private BigDecimal originalQuantity;

    /**
     * 原始金额（层建立金额）。
     */
    private BigDecimal originalAmount;

    /**
     * 剩余数量（层可结转余量）。
     */
    private BigDecimal remainingQuantity;

    /**
     * 剩余金额（层可结转余额）。
     */
    private BigDecimal remainingAmount;

    /**
     * 层状态（1 活跃）。
     */
    private Integer layerStatus;

    /**
     * 层开启时间。
     */
    private LocalDateTime openedAt;

    /**
     * 租户 ID（写入行显式继承来源行，跨租户物化）。
     */
    private Long tenantId;

    /**
     * 组织 ID（写入行显式继承来源行）。
     */
    private Long orgId;

    /**
     * 操作人 ID。
     */
    private Long operatorId;
}
