package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 一条产品或SKU明细变更后的最终数量；执行时直接写入，不再次计算增减数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param id 原供货计划SKU行、供货来源产品行或销售产品行ID
 * @param firstQuantity 按使用场景表示：计划标品数量、来源供本销售数量saleNum，或尚未提交的标品数量
 * @param secondQuantity 按使用场景表示：计划赠品数量、来源保留的已入库数量，或尚未提交的赠品数量
 */
public record SaleChangeQuantityTarget(Long id, BigDecimal firstQuantity, BigDecimal secondQuantity) {
}
