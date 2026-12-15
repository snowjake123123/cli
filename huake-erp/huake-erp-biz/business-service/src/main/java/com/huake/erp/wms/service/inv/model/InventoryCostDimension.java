package com.huake.erp.wms.service.inv.model;

/**
 * 库存成本核算维度。
 *
 * @author kimi0614
 * @since 2026-08-14
 * @param pdId 产品 ID
 * @param skuPdId SKU 产品 ID
 * @param warehouseType 库存类型: 1 标品 2 赠品库 3 次品库 4 直发
 * @param costScopeType 成本范围: 0 公共库存 1 订单专项库存
 * @param relatedOrderType 关联订单类型，公共库存使用 0
 * @param relatedOrderId 关联订单 ID，公共库存使用 0
 * @param relatedOrderLineId 关联订单产品行 ID，公共库存使用 0
 */
public record InventoryCostDimension(Long pdId,
                                     Long skuPdId,
                                     Integer warehouseType,
                                     Integer costScopeType,
                                     Integer relatedOrderType,
                                     Long relatedOrderId,
                                     Long relatedOrderLineId) {
}
