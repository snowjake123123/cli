package com.huake.erp.wms.service.inv.model;

import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 一次库存成本事件的双账结转结果。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostSettlementResult {

    /**
     * 本次结转使用的 WMS 实际事实，供成本结果回写 WMS。
     */
    private List<CostActualFact> actualFacts;

    /** 当前事件的稳定结转键前缀。 */
    private String settlementOrderKey;

    /** FIFO 结转记录。 */
    private List<WmsInventoryCostSettlement> fifoSettlements;

    /** MWAM 结转记录。 */
    private List<WmsInventoryCostSettlement> mwamSettlements;

    /** ERP 业务行聚合成本结果。 */
    private List<CostLineResult> lineCostResults;

    /** 参数选中成本方法的总库存成本。 */
    private BigDecimal totalInventoryCost;

    /** ERP 原业务总金额。 */
    private BigDecimal totalBusinessAmount;

    /** 选中成本减业务金额的总差异。 */
    private BigDecimal totalVarianceAmount;
}
