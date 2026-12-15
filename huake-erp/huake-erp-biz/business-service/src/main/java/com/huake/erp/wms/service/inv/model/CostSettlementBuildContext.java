package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 双账成本结转实体组装上下文。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostSettlementBuildContext {

    /** 成本事件命令。 */
    private CostEventCommand command;

    /** WMS 实际库存事实。 */
    private CostActualFact fact;

    /** 成本维度。 */
    private InventoryCostDimension dimension;

    /** 结转类型。 */
    private Integer settlementType;

    /** ERP 业务行稳定键。 */
    private String lineKey;

    /** FIFO 成本金额。 */
    private BigDecimal fifoAmount;

    /** MWAM 成本金额。 */
    private BigDecimal mwamAmount;

    /** ERP 原业务金额。 */
    private BigDecimal businessAmount;

    /** 成本计算结果载荷。 */
    private String resultPayload;

    /** 本组双账统一的成本入账时间。 */
    private LocalDateTime costPostingAt;

    /** 业务发生时参数选中的成本方法。 */
    private Integer selectedCostMethod;
}
