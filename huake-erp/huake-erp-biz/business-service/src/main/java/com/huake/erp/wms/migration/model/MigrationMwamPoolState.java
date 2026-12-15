package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 历史成本回放中的移动加权平均池状态。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationMwamPoolState {

    private BigDecimal quantity = BigDecimal.ZERO;

    private BigDecimal amount = BigDecimal.ZERO;
}

