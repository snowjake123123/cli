package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 一条采购、生产、委外或库存供货来源中，为本销售保留及允许减少的数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param productId 来源产品行ID，库存来源使用原计划SKU行ID
 * @param saleQuantity 该供货来源目前供本销售使用的数量
 * @param retainedQuantity 该来源实际入库后，减去历次已释放销售占用的剩余数量
 * @param protectedQuantity 本来源已完成直发与普通出库必须保留的最低数量，重叠部分不重复累计
 * @param releasableQuantity 未出库且未被其他库存操作临时锁定的可释放数量，含撤销拣货或分配后可释放的部分
 * @param directlyReleasableQuantity 尚未分配、可以直接释放的数量
 * @param unpickedReleasableQuantity 已分配但未拣货，取消分配后即可释放的数量
 */
public record SaleChangeQuantitySource(Long productId, BigDecimal saleQuantity, BigDecimal retainedQuantity,
                                       BigDecimal protectedQuantity, BigDecimal releasableQuantity,
                                       BigDecimal directlyReleasableQuantity, BigDecimal unpickedReleasableQuantity) {
}
