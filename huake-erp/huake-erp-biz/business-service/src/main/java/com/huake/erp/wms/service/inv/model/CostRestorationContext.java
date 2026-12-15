package com.huake.erp.wms.service.inv.model;

import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 原出库成本恢复上下文。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostRestorationContext {

    /** 原 FIFO 成本结转。 */
    private WmsInventoryCostSettlement originalFifoSettlement;

    /** 当前退货、退料或冲销事实。 */
    private CostActualFact fact;

    /** 本次恢复占原出库数量的比例。 */
    private BigDecimal ratio;

    /**
     * 本次恢复后是否已达到原出库全部数量。
     */
    private boolean finalRestoration;

    /** 本次 FIFO 恢复金额。 */
    private BigDecimal fifoAmount;

    /** 本次 MWAM 恢复金额。 */
    private BigDecimal mwamAmount;

    /** 聚合后的成本层恢复计划。 */
    private Map<Long, InventoryCostLayerChange> layerChanges;

    /** 聚合后的成本池恢复计划。 */
    private Map<Long, InventoryCostPoolChange> poolChanges;

    /** 当前成本事件命令。 */
    private CostEventCommand command;

    /** 当前事实实际恢复的 FIFO 层明细。 */
    private List<InventoryCostLayerChange> factLayerChanges;

    /**
     * 此前已恢复的原 FIFO 层数量。
     */
    private Map<Long, BigDecimal> restoredLayerQuantities;

    /**
     * 此前已恢复的原 FIFO 层金额。
     */
    private Map<Long, BigDecimal> restoredLayerAmounts;

    /**
     * 跨仓还原时按原出库源层记录的还原进度（layerId=源层 ID），供后续部分还原预算与对账追溯解析。
     */
    private List<Map<String, Object>> sourceLayerRestores;
}
