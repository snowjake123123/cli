package com.huake.erp.business.internal.model;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 减量前某张已提交供货计划中同一SKU和备货方式的数量；计算过程中保留已出库和已完成直发数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param planId 原供货计划ID，执行中及完成计划均参与
 * @param submitDate 原计划真实提交时间
 * @param productSkuId 原计划SKU行ID
 * @param saleProductId 原销售产品行ID
 * @param skuPdId SKU主数据ID
 * @param stockUpType 备货方式：0库存、1采购、2生产、5委外
 * @param normalQuantity 本张供货计划本SKU及备货方式的标品数量
 * @param giveawayQuantity 本张供货计划本SKU及备货方式的赠品数量
 * @param normalOutboundQuantity 已出库的标品数量，包含直发和普通出库
 * @param giveawayOutboundQuantity 已出库的赠品数量，包含直发和普通出库
 * @param directQuantity 各已完成工厂批次的实际入库数量，按实收明细去重
 * @param directOutboundQuantity 能归入上述批次的直发有效出库量
 * @param completedFactoryReference 该原产品行和SKU是否有关联的已完成工厂发货明细
 * @param sources 该计划SKU对应的全部供货来源；各来源共用同一份标品、赠品数量
 */
public record SaleChangeQuantityGroup(Long planId, Date submitDate, Long productSkuId, Long saleProductId,
                                      Long skuPdId, Integer stockUpType,
                                      BigDecimal normalQuantity, BigDecimal giveawayQuantity,
                                      BigDecimal normalOutboundQuantity, BigDecimal giveawayOutboundQuantity,
                                      BigDecimal directQuantity, BigDecimal directOutboundQuantity,
                                      boolean completedFactoryReference, List<SaleChangeQuantitySource> sources) {
}
