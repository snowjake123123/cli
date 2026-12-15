package com.huake.erp.wms.service.inv;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 盘盈借价的成本层追溯结果。
 *
 * @param unitCost 单位成本
 * @param sourceCostLayerId 来源成本层ID
 * @param effectiveAt 成本层生效时间
 * @param matchedWarehouseType 实际命中的库存类型
 */
public record ProfitCostPriceResult(BigDecimal unitCost, Long sourceCostLayerId,
                                    LocalDateTime effectiveAt, Integer matchedWarehouseType) {
}
