package com.huake.erp.business.service.wms.model;

import java.math.BigDecimal;

/**
 * 供货计划精确备货桶承诺行。
 *
 * @param sourceProductId 销售订单或售后服务单产品行 ID
 * @param pdId 产品 ID
 * @param skuPdId SKU 产品 ID
 * @param stockUpType 备货方式：0 库存、1 采购、2 生产、5 委外
 * @param warehouseType 仓库类型
 * @param quantity 生命周期目标总量
 * @param targetGroupId 供货计划 SKU 行 ID，用于兼容组合备货方式的总量分配
 * @param nodeBillLineId 供货计划产品行 ID，用于建立 WMS 节点单据明细关系
 * @author kimi0614
 * @since 2026-08-17
 */
public record SupplyPlanCommitmentLine(Long sourceProductId,
                                       Long pdId,
                                       Long skuPdId,
                                       Integer stockUpType,
                                       Integer warehouseType,
                                       BigDecimal quantity,
                                       Long targetGroupId,
                                       Long nodeBillLineId) {

    /**
     * 使用合并后的目标数量创建同维度承诺行。
     *
     * @param target 合并后的目标数量
     * @return 新承诺行
     */
    public SupplyPlanCommitmentLine withQuantity(BigDecimal target) {
        return new SupplyPlanCommitmentLine(sourceProductId, pdId, skuPdId, stockUpType, warehouseType, target,
                targetGroupId, nodeBillLineId);
    }

    /**
     * 返回 WMS 请求项稳定键。
     *
     * @return 精确备货桶稳定键
     */
    public String requestKey() {
        return sourceProductId + ":" + skuPdId + ":" + warehouseType + ":" + stockUpType;
    }
}
