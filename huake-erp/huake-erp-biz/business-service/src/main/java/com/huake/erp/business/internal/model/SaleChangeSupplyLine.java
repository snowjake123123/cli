package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 计算销售变更数量时使用的采购、生产或委外产品明细。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param orderType 来源订单类型
 * @param orderId 来源订单主键
 * @param planId 供货计划主键
 * @param productId 来源产品行主键
 * @param spuSnapshotId 原产品快照ID
 * @param skuSnapshotId 原SKU快照ID
 * @param stockUpType 备货方式：1采购、2生产、5委外
 * @param saleQuantity 当前属于该销售的供货份额
 */
public record SaleChangeSupplyLine(
        Integer orderType,
        Long orderId,
        Long planId,
        Long productId,
        Long spuSnapshotId,
        Long skuSnapshotId,
        Integer stockUpType,
        BigDecimal saleQuantity) {
}
