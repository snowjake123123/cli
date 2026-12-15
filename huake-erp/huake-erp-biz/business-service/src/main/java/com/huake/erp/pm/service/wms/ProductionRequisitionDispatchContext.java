package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 生产领料审核派发上下文，固化审核前状态和物料行快照，完成事务不重新推断当前单据。
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Getter
@Setter
public class ProductionRequisitionDispatchContext {

    /**
     * 生产领料单 ID。
     */
    private Long requisitionId;

    /**
     * 来源生产任务单 ID。
     */
    private Long sourceOrderId;

    /**
     * 生产领料单编号。
     */
    private String billCode;

    /**
     * 生产领料单制单人 ID。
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
    private Integer flowState;

    /**
     * 完成后应保持的审核流程状态：启用审批为已同意，未启用审批为无审批。
     */
    private Integer targetFlowState;

    /**
     * 登记时单据状态。
     */
    private Integer billStatus;

    /**
     * 登记时领料状态。
     */
    private Integer requisitionStatus;

    /**
     * 生产领料物料行快照。
     */
    private List<ProductionRequisitionMaterialDispatchContext> materials;
}
