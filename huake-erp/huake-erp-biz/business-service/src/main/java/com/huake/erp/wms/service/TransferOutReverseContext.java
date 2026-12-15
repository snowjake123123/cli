package com.huake.erp.wms.service;

import lombok.Getter;
import lombok.Setter;

/**
 * 调拨出库驳回派发上下文：单据 ID 与驳回前状态快照，在登记事务内固化，
 * 完成事务按快照做 CAS 回落，不从当前单据状态重新推断。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class TransferOutReverseContext {

    /**
     * 调拨出库单 ID。
     */
    private Long orderId;

    /**
     * 驳回前单据状态，完成事务 CAS 更新的期望值。
     */
    private Integer orderStatus;

    /**
     * 驳回前审批状态，完成事务 CAS 更新的期望值。
     */
    private Integer approvalStatus;
}
