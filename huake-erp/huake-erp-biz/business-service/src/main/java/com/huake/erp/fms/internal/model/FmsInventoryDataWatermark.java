package com.huake.erp.fms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 库存对账 ERP 近似变更水位。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
public class FmsInventoryDataWatermark {
    private LocalDateTime updateTime;
    private Long id;
}
