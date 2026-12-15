package com.huake.erp.wms.service.inv.model;

import java.math.BigDecimal;

/**
 * 已证明的原出库层消费预算，不包含或推定历史数据库状态与版本。
 *
 * @param layerId 真实成本层主键
 * @param quantity 实际消费数量
 * @param amount 实际消费金额，与历史记账金额分别保留
 * @author kimi0614
 * @since 2026-10-17
 */
public record InventoryCostLayerConsumption(Long layerId, BigDecimal quantity, BigDecimal amount) {
}
