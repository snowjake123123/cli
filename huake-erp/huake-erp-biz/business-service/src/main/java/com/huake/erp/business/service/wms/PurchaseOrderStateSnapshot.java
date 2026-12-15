package com.huake.erp.business.service.wms;

import lombok.Getter;
import lombok.Setter;

/**
 * 采购子单事件后状态快照，随派发组固化，供人工处置时核对。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@Setter
public class PurchaseOrderStateSnapshot {

    /**
     * 采购子单 ID。
     */
    private Long orderId;

    /**
     * 事件后单据状态。
     */
    private Integer orderStatus;

    /**
     * 事件后流程状态。
     */
    private Integer flowState;
}
