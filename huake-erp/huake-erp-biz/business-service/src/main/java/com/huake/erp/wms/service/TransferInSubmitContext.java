package com.huake.erp.wms.service;

import lombok.Getter;
import lombok.Setter;

/**
 * 调拨入库提交派发上下文：单据 ID 与提交前状态快照，在登记事务内固化，
 * 完成事务按快照做 CAS 更新，不从当前单据状态重新推断。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class TransferInSubmitContext {

    /**
     * 调拨入库单 ID。
     */
    private Long inOrderId;

    /**
     * 提交前单据状态，完成事务 CAS 更新的期望值。
     */
    private Integer orderStatus;
}
