package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 原出库成本累计恢复进度。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Getter
@Setter
public class CostRestorationProgress {

    /**
     * 本次恢复占原出库数量的比例。
     */
    private BigDecimal ratio;

    /**
     * 本次恢复后是否已达到原出库全部数量。
     */
    private boolean finalRestoration;

    /**
     * 本次应恢复的 FIFO 金额。
     */
    private BigDecimal fifoAmount;

    /**
     * 本次应恢复的 MWAM 金额。
     */
    private BigDecimal mwamAmount;

    /**
     * 此前已恢复的原 FIFO 层数量。
     */
    private Map<Long, BigDecimal> restoredLayerQuantities;

    /**
     * 此前已恢复的原 FIFO 层金额。
     */
    private Map<Long, BigDecimal> restoredLayerAmounts;
}
