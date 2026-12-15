package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * ERP 对一次库存成本事件的预期产品行。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostExpectedLine {

    /** ERP 业务行稳定键。 */
    private String lineKey;

    /** 来源单据产品行 ID，入库无来源行时为 0。 */
    private Long sourceLineId;

    /** 实际执行单据产品行 ID。 */
    private Long executionLineId;

    /**
     * 销售出库单产品行 ID，用于成本结果回写出库 SKU 成本字段时定位行。
     * 普通仓出库执行行即出库单产品行，可空；直发出库执行行锚出运计划产品行，
     * 必须单独携带出库单产品行，否则回写按执行行查 SKU 恒空导致成本结转失败。
     */
    private Long outboundLineId;

    /** 产品 ID。 */
    private Long pdId;

    /** SKU 产品 ID。 */
    private Long skuPdId;

    /** 库存类型: 1 标品 2 赠品库 3 次品库 4 直发。 */
    private Integer warehouseType;

    /**
     * 成本范围: 0 公共库存 1 订单专项库存，null 表示不按成本范围区分。
     * 同一执行行按备货方式拆成专项与公共多条预期行时，必须设置该字段区分行身份。
     */
    private Integer costScopeType;

    /** WMS 写操作确认成功的预期数量。 */
    private BigDecimal expectedQuantity;

    /**
     * 备货方式到成本范围的映射，与 WMS 库存归属 isDedicatedStockUpType 口径一致：
     * 采购(1)/生产(2)/委外(5) 为订单专项，其余为公共。
     *
     * @param stockUpType 备货方式
     * @return 0 公共 1 订单专项
     */
    public static int costScopeOfStockUpType(Integer stockUpType) {
        return stockUpType != null && (stockUpType == 1 || stockUpType == 2 || stockUpType == 5) ? 1 : 0;
    }
}
