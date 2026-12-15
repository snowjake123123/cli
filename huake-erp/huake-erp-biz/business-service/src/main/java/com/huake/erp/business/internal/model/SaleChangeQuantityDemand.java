package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 原销售产品数量与变更后数量的对照；每个原产品行只计算一次。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param productId 原销售产品行ID
 * @param productLabel 错误提示使用的产品编码及名称
 * @param normalQuantity 正式标品数量
 * @param giveawayQuantity 正式赠品数量
 * @param targetNormalQuantity 变更后标品数量
 * @param targetGiveawayQuantity 变更后赠品数量
 * @param removed 是否删除该原产品行：版本中已缺失、明确删除或标品赠品均为零
 */
public record SaleChangeQuantityDemand(Long productId, String productLabel,
                                       BigDecimal normalQuantity, BigDecimal giveawayQuantity,
                                       BigDecimal targetNormalQuantity, BigDecimal targetGiveawayQuantity,
                                       boolean removed) {
}
