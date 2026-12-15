package com.huake.erp.wms.service;

import lombok.Getter;
import lombok.Setter;

/**
 * 调拨出库审核派发上下文：单据 ID 与审核前状态快照，在登记事务内固化，
 * 完成事务按快照做 CAS 更新并生成调拨入库单，不从当前单据状态重新推断。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@Setter
public class TransferOutDispatchContext {

    /**
     * 调拨出库单 ID。
     */
    private Long orderId;

    /**
     * 审核前单据状态，完成事务 CAS 更新的期望值。
     */
    private Integer orderStatus;

    /**
     * 审核前审批状态，完成事务 CAS 更新的期望值。
     */
    private Integer approvalStatus;

    /**
     * 完成后应保持的审核状态：启用审批为已同意，未启用审批为无审批。
     */
    private Integer targetApprovalStatus;
}
