package com.huake.erp.wms.service.inv;

import java.util.List;

/**
 * 盘盈批次成本查询参数。
 *
 * @param tenantId 租户ID
 * @param orgId 组织ID
 * @param warehouseType 当前库存类型
 * @param keys 盘盈批次键
 */
public record ProfitCostPriceQueryCommand(Long tenantId, Long orgId, Integer warehouseType,
                                          List<ProfitCostPriceKey> keys) {
}
