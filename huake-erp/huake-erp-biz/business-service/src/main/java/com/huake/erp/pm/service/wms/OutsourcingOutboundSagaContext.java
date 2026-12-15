package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 委外发料审核 Saga 上下文，固化审核前单据状态、物料成本快照和执行单信息，
 * 完成事务不重新读取可变单据。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class OutsourcingOutboundSagaContext {

    /**
     * 委外出库单 ID。
     */
    private Long outboundId;

    /**
     * 来源委外拣配单 ID。
     */
    private Long sourceOrderId;

    /**
     * 委外出库单编号。
     */
    private String billCode;

    /**
     * 委外出库单制单人 ID。
     */
    private Long preparedBy;

    /**
     * 业务组织 ID。
     */
    private Long orgId;

    /**
     * 业务租户 ID。
     */
    private Long tenantId;

    /**
     * 审核登记操作人 ID。
     */
    private Long operatorId;

    /**
     * 登记时审核流程状态。
     */
    private Integer flowStatus;

    /**
     * 完成后应保持的审核流程状态：启用审批为已同意，未启用审批为无审批。
     */
    private Integer targetFlowStatus;

    /**
     * 登记时单据状态。
     */
    private Integer billStatus;

    /**
     * 委外出库物料行成本快照。
     */
    private List<OutsourcingOutboundMaterialContext> materials;
}
