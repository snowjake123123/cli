package com.huake.erp.wms.internal.model;

import java.math.BigDecimal;

/**
 * 一张销售出库单已回写的来源数量，随完成步骤结果保存，冲销按原分类扣回。
 *
 * @author 杨海生
 * @since 2026-11-12
 * @param saleType 销售单类型
 * @param saleId 销售单主键
 * @param saleProductId 原销售产品行
 * @param supplyProductId 原供货计划产品行
 * @param supplySkuId 原供货计划 SKU 行
 * @param outboundSkuId 本张出库 SKU 行
 * @param invoiceProductId 本次出库对应的原出运产品行ID
 * @param skuPdId SKU主数据ID
 * @param stockUp 备货方式
 * @param normal 标品实际出库量
 * @param giveaway 赠品实际出库量
 */
public record InvoiceOutboundQuantityLine(Integer saleType, Long saleId, Long saleProductId,
                                          Long supplyProductId, Long supplySkuId, Long outboundSkuId,
                                          Long invoiceProductId, Long skuPdId, Integer stockUp,
                                          BigDecimal normal, BigDecimal giveaway) {
}
