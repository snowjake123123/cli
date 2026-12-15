package com.huake.erp.business.internal.model;

import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import java.util.List;

/**
 * 计算销售变更时读取的供货计划、供货订单、入库单和工厂发货单；草稿上的整单数量不能重复计入待供数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param plans 同一销售订单类型及ID下的全部有效供货计划
 * @param products 计划SPU及本批SKU行
 * @param supplies 采购、生产、委外等供货产品行，保留所属订单ID
 * @param entries 全部相关入库行，完成行只读
 * @param factories 全部关联工厂发货单，以工厂单自身状态判断是否完成
 * @param factoryProducts 工厂发货明细，用于确定对应原产品及SKU需保留的已完成直发数量
 */
public record SaleChangeSupplyFacts(List<BizSupplyPlanBase> plans, List<BizSupplyPlanProduct> products,
                                   List<SaleChangeSupplyLine> supplies, List<SaleChangeEntryLine> entries,
                                   List<BizFactoryInvoiceOrder> factories, List<BizFactoryInvoiceProduct> factoryProducts) {
}
