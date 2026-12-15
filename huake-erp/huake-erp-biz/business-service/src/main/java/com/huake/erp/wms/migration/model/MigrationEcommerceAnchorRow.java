package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 迁移电商行锚修正的 ERP 侧映射行（订单 SKU 行 → 订单产品行 / 出库单 SKU 行）。
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Getter
@Setter
public class MigrationEcommerceAnchorRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单 ID。
     */
    private Long orderId;

    /**
     * 订单编号。
     */
    private String orderCode;

    /**
     * 订单类型（135/136）。
     */
    private Integer orderType;

    /**
     * 组织 ID。
     */
    private Long orgId;

    /**
     * 租户 ID。
     */
    private Long tenantId;

    /**
     * 订单产品行 ID（占用/节点行锚正确值）。
     */
    private Long productLineId;

    /**
     * 订单 SKU 行 ID（迁移错误锚当前值 + 分配行键正确值）。
     */
    private Long skuLineId;

    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;

    /**
     * 出库单 ID（订单尚无出库单时为空）。
     */
    private Long eckBillId;

    /**
     * 出库单 SKU 行 ID（分配执行行锚正确值，订单尚无出库单时为空）。
     */
    private Long eckSkuLineId;
}
