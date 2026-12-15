package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 旧库存动作来源查询投影。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationLegacyActionRecord {

    /**
     * 来源租户 ID。
     */
    private Long tenantId;
    /**
     * 来源组织 ID。
     */
    private Long orgId;

    /**
     * 来源记录主键。
     */
    private Long sourceId;
    /**
     * 组合来源稳定键，用于余额批次身份的幂等。
     */
    private String sourceStableKey;
    /**
     * 库存余额主键。
     */
    private Long invId;
    /**
     * 入库记录主键。
     */
    private Long ibdId;
    /**
     * 冻结记录主键。
     */
    private Long frzId;
    /**
     * 绑定记录主键。
     */
    private Long bindId;
    /**
     * 关系单据主键。
     */
    private Long relationId;

    /**
     * 关系单据类型。
     */
    private Integer relationOrderType;

    /**
     * 关系单据 ID。
     */
    private Long relationOrderId;

    /**
     * 关系单据编号。
     */
    private String relationOrderCode;

    /**
     * 关系单据制单人 ID。
     */
    private Long relationOrderCreatorId;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * SKU ID。
     */
    private Long skuPdId;

    /**
     * 仓位 ID。
     */
    private Long positionId;
    /**
     * 来源生效时间。
     */
    private LocalDateTime effectiveAt;
    /**
     * 来源数量。
     */
    private BigDecimal quantity;
    /**
     * 有效 IBD 剩余可用数量合计（余额来源专属，与净存量同口径过滤）。
     */
    private BigDecimal availableQuantity;
    /**
     * 有效 IBD 剩余库存数量合计（余额来源专属，用于与净存量互核）。
     */
    private BigDecimal inventoryQuantityV2;
    /**
     * 历史业务单价。
     */
    private BigDecimal unitPrice;
    /**
     * 历史业务金额。
     */
    private BigDecimal amount;
    /**
     * 冻结记录已释放数量。
     */
    private BigDecimal releasedQuantity;
    /**
     * 经绑定终结的冻结量（分配出库消耗），区别于释放量；用于回放占用行的已分配数量。
     */
    private BigDecimal allocatedQuantity;
    /**
     * 来源状态。
     */
    private Integer recordStatus;
    /**
     * 出库或入库冲回时间。
     */
    private LocalDateTime rushBackTime;
    /**
     * 出库时间命中的绑定候选数。
     */
    private Long bindingCandidateCount;
    /**
     * 旧锁定数量。
     */
    private BigDecimal lockCount;
    /**
     * 锁定入库记录。
     */
    private Long lockedInboundId;
    /**
     * 锁定关系单据。
     */
    private Long lockedRelationId;
    /**
     * 旧仓库。
     */
    private Long warehouseId;
    /**
     * 盘点保护 ID。
     */
    private Long guardId;
    /**
     * 盘点单 ID。
     */
    private Long checkId;

    /**
     * ERP 阶段 0 生成的历史系统批次初始化主键。
     */
    private Long systemBatchId;
    /**
     * 来源仓库类型。
     */
    private Integer warehouseType;
    /**
     * 来源库存类型。
     */
    private Integer stockUpType;
    /**
     * 来源库存归属：0 公共，1 专属。
     */
    private Integer ownershipType;
    /**
     * 入库实收来源明细稳定主键。
     */
    private Long inboundReceiptDetailId;
    /**
     * 出库执行产品行主键。
     */
    private Long executionLineId;
    /**
     * 出库执行产品行稳定键。
     */
    private String executionLineKey;
    /**
     * 拣配包装单主键，销售/电商出库需要有值。
     */
    private Long packingId;
    /**
     * 拣配包装单编号（无包装事实时为空）。
     */
    private String packingBillCode;
    /**
     * 拣配包装单制单人 ID（无包装事实时为空）。
     */
    private Long packingBillCreatorId;
    /**
     * 拣配包装单状态。
     */
    private Integer packingStatus;
    /**
     * 拣配包装 SKU 实际数量。
     */
    private BigDecimal packingQuantity;
    /**
     * 关联单据产品行主键。
     */
    private Long relationOrderLineId;

    /**
     * 盘点单编号。
     */
    private String checkCode;
    /**
     * 盘点单制单人 ID（旧盘点单取盘点负责人 warehouse_leader）。
     */
    private Long checkCreatorId;
    /**
     * 盘点保护创建时间。
     */
    private LocalDateTime guardCreatedAt;

    /**
     * 已出库业务单据最后修改人。
     */
    private Long costModifiedBy;

    /**
     * 已出库业务单据最后修改时间。
     */
    private LocalDateTime costModifiedAt;

    /**
     * 已出库业务单据产品行成本金额。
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

