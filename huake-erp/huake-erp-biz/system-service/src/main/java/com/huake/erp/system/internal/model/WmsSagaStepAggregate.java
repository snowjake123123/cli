package com.huake.erp.system.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * ERP WMS Saga 步骤聚合事实。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
public class WmsSagaStepAggregate {

    /** 未完成且会影响在途关闭的 Saga 步骤数量。 */
    private Integer pendingCount;

    /** 预留的未完成数量聚合，本次 Saga 步骤不保存业务数量。 */
    private BigDecimal pendingQuantity;
}
