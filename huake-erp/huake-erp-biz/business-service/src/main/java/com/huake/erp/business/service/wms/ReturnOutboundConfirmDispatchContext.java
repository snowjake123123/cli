package com.huake.erp.business.service.wms;

import lombok.Getter;
import lombok.Setter;

/**
 * 供应退货出库审核派发上下文：出库单与来源退货单身份及审核时状态快照，
 * 在登记事务内固化，完成事务按快照 CAS 更新已出库并回写退货单完成。
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Getter
@Setter
public class ReturnOutboundConfirmDispatchContext {

    /**
     * 退货出库单 ID。
     */
    private Long outboundBillId;

    /**
     * 来源供应退货单 ID。
     */
    private Long sourceOrderId;

    /**
     * 登记时出库单状态，完成事务 CAS 更新的期望值。
     */
    private Integer billStatus;

    /**
     * 登记时审批状态，完成事务 CAS 更新的期望值。
     */
    private Integer flowStatus;

    /**
     * 完成后应保持的审核流程状态：启用审批为已同意，未启用审批为无审批。
     */
    private Integer targetFlowStatus;
}
