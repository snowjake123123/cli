package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * FIFO 成本层批量 CAS 变更项。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class InventoryCostLayerChange {

    /** 成本层 ID。 */
    private Long layerId;

    /** 原剩余数量。 */
    private BigDecimal oldQuantity;

    /** 原剩余金额。 */
    private BigDecimal oldAmount;

    /** 新剩余数量。 */
    private BigDecimal newQuantity;

    /** 新剩余金额。 */
    private BigDecimal newAmount;

    /** 原状态。 */
    private Integer oldStatus;

    /** 新状态。 */
    private Integer newStatus;

    /** 原乐观锁版本。 */
    private Long oldVersion;
}
