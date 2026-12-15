package com.huake.erp.business.internal.model;

import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import java.util.List;
import java.util.Map;

/**
 * 销售变更审批通过时保存的完整执行方案；失败重试时继续使用原方案，不重新选择库存来源。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param sale 原销售订单类型和ID
 * @param demands 各原销售产品行变更前和变更后的合同数量
 * @param facts 减量前已核对的供货、入库和出库数据，用于校验数量及来源对应关系
 * @param plan 各张原单据产品行或SKU行变更后的最终数量
 * @param actions 登记时保存的普通库存撤拣、撤配及释放占用请求
 * @param diff 完整合同差异，金额及消息沿原业务规则
 * @param factoryIds 本次减量所涉及采购订单下的未完成工厂发货单ID
 * @param saleLinesBySnapshot 已核对的一一对应关系：销售产品快照ID到原销售产品行ID
 * @param writes 登记任务前保存的各张ERP单据最终数量
 */
public record SaleChangeQuantityExecution(ReservationBillInfoDto sale, List<SaleChangeQuantityDemand> demands,
                                         SaleChangeQuantityFacts facts, SaleChangeQuantityPlan plan,
                                         SaleChangeQuantityActions actions, BizSaleChangeReqVo diff, List<Long> factoryIds,
                                         Map<Long, Long> saleLinesBySnapshot, SaleChangeQuantityWrites writes) {
}
