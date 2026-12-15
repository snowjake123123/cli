package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 历史库存动作三层单据查询投影。
 *
 * @author kimi0614
 * @since 2026-09-17
 */
@Getter
@Setter
public class MigrationActionTraceSourceRecord {

    /**
     * 来源记录主键。
     */
    private Long sourceId;
    /**
     * 业务场景编码。
     */
    private String sceneCode;
    /**
     * 库存动作类型。
     */
    private Integer actionType;
    /**
     * 动作稳定键。
     */
    private String actionKey;
    /**
     * 源头单据类型。
     */
    private Integer originBillType;
    /**
     * 源头单据 ID。
     */
    private Long originBillId;
    /**
     * 源头单据编号。
     */
    private String originBillCode;
    /**
     * 源头单据制单人 ID。
     */
    private Long originBillCreatorId;
    /**
     * 源头单据产品行 ID。
     */
    private Long originLineId;
    /**
     * 业务单据类型。
     */
    private Integer businessBillType;
    /**
     * 业务单据 ID。
     */
    private Long businessBillId;
    /**
     * 业务单据编号。
     */
    private String businessBillCode;
    /**
     * 业务单据制单人 ID。
     */
    private Long businessBillCreatorId;
    /**
     * 业务产品行 ID。
     */
    private Long businessLineId;
    /**
     * 执行节点单据类型。
     */
    private Integer executionBillType;
    /**
     * 执行节点单据 ID。
     */
    private Long executionBillId;
    /**
     * 执行节点单据编号。
     */
    private String executionBillCode;
    /**
     * 执行节点单据制单人 ID。
     */
    private Long executionBillCreatorId;
    /**
     * 执行节点产品行 ID。
     */
    private Long executionLineId;
    /**
     * 执行节点产品行的业务数量（生产物料行为应领数量），供冻结按物料行拆分占用使用；其它行类型可为空。
     */
    private java.math.BigDecimal executionLineQuantity;
    /**
     * 供货计划单 ID。
     */
    private Long supplyPlanBillId;
    /**
     * 供货计划单编号。
     */
    private String supplyPlanBillCode;
    /**
     * 供货计划单制单人 ID。
     */
    private Long supplyPlanBillCreatorId;
    /**
     * 供货计划产品行 ID。
     */
    private Long supplyPlanLineId;
    /**
     * 该行业务上是否必须存在供货计划（仅补货链经供货计划生成的采购行）；为否时供货计划引用允许缺失。
     */
    private Boolean supplyPlanRequired;
    /**
     * 该行业务上是否必须回溯关联订单（回溯目标单据在库存在）；目标已删除时为否，引用允许缺失。
     */
    private Boolean relatedOrderRequired;
    /**
     * 关联订单类型。
     */
    private Integer relatedOrderBillType;
    /**
     * 关联订单 ID。
     */
    private Long relatedOrderBillId;
    /**
     * 关联订单编号。
     */
    private String relatedOrderBillCode;
    /**
     * 关联订单制单人 ID。
     */
    private Long relatedOrderBillCreatorId;
    /**
     * 关联订单产品行 ID。
     */
    private Long relatedOrderLineId;
}
