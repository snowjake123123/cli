package com.huake.erp.business.internal.model;

import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import java.util.List;
import java.util.Map;

/**
 * 任务登记前计算好的各张业务单据最终数量；失败重试时不重新分配数量。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param planSkus 原供货计划各SKU行需更新的最终数量
 * @param planProducts 销售订单数量及按供货计划提交时间累计的已安排数量
 * @param purchases 原采购产品行变更后供本销售使用的数量
 * @param production 原生产产品行变更后供本销售使用的数量
 * @param outsourcing 原委外产品行变更后供本销售使用的数量
 * @param shipment 出运、拣配及出库单需更新的数量，以及需取消的审批
 * @param entryBudgets 按入库类型保存的未完成入库单中为本销售保留的待入库数量
 */
public record SaleChangeQuantityWrites(List<BizSupplyPlanProductSku> planSkus,
                                      List<BizSupplyPlanProduct> planProducts,
                                      List<SaleChangeQuantityTarget> purchases,
                                      List<SaleChangeQuantityTarget> production,
                                      List<SaleChangeQuantityTarget> outsourcing,
                                      Map<Integer, List<SaleChangeQuantityTarget>> entryBudgets, SaleChangeShipmentPlan shipment) {
}
