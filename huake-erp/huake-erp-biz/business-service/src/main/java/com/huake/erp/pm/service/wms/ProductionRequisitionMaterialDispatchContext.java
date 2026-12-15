package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 生产领料物料行派发快照，固化 WMS 成功后成本结转和生产任务数量回写所需字段。
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Getter
@Setter
public class ProductionRequisitionMaterialDispatchContext {

    /**
     * 生产领料单物料行 ID。
     */
    private Long materialId;

    /**
     * 生产任务单物料行 ID。
     */
    private Long productionMaterialId;

    /**
     * 产品 SPU ID。
     */
    private Long pdId;

    /**
     * 产品 SKU ID。
     */
    private Long skuPdId;

    /**
     * 本次领料数量。
     */
    private BigDecimal materialQuantity;

    /**
     * 登记时保存的本次出库成本基准。
     */
    private BigDecimal outboundCost;
}
