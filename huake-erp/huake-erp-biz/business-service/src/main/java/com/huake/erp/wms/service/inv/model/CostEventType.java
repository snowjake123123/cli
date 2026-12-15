package com.huake.erp.wms.service.inv.model;

/**
 * 库存成本事件类型。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
public enum CostEventType {

    /** 普通入库。 */
    INBOUND,

    /** 普通出库，包含采购和生产退货出库。 */
    OUTBOUND,

    /** 销售退货或生产、委外退料入库。 */
    RETURN_INBOUND,

    /** 冲销入库。 */
    REVERSE_INBOUND,

    /** 冲销出库。 */
    REVERSE_OUTBOUND,

    /** 同组织同库存类型调拨，不进入成本编排。 */
    TRANSFER,

    /** 销售专项库存归属转为公共库存。 */
    OWNERSHIP_TRANSFER
}
