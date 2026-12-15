package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 成本池批量 CAS 变更项。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class InventoryCostPoolChange {

    /** 成本池 ID。 */
    private Long poolId;

    /** 原成本数量。 */
    private BigDecimal oldQuantity;

    /** 原成本金额。 */
    private BigDecimal oldAmount;

    /** 新成本数量。 */
    private BigDecimal newQuantity;

    /** 新成本金额。 */
    private BigDecimal newAmount;

    /** 新平均单位成本。 */
    private BigDecimal newAverageCost;

    /** 本次结转顺序键。 */
    private String settlementOrderKey;

    /** 原乐观锁版本。 */
    private Long oldVersion;
}
