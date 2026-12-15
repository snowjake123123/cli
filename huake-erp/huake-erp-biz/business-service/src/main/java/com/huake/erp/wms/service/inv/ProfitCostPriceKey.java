package com.huake.erp.wms.service.inv;

/**
 * 盘盈借价批次身份。仓位不属于成本层身份，同一批次在不同仓位仍取同一最近实收价。
 *
 * @param skuPdId SKU产品ID
 * @param warehouseType 库存类型
 * @param systemBatchNo 系统批次号
 * @param systemBatchType 系统批次来源类型
 * @param externalBatchNo 外部批次号
 */
public record ProfitCostPriceKey(Long skuPdId, Integer warehouseType, String systemBatchNo,
                                 Integer systemBatchType, String externalBatchNo) {
}
