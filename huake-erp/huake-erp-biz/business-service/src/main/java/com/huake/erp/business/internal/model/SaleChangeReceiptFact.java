package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 销售供货来源与入库实收明细的对应关系；只查询已确认属于该销售来源的实收明细。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param sourceProductId 供货订单产品行ID
 * @param entryType 入库业务类型
 * @param entryId 入库单主键
 * @param entryProductId 实际入库产品行ID；超量入库拆分的临时行还原后，仍使用原入库产品行ID
 * @param receiptId WMS实际入库实收明细主键
 * @param warehouseType 仓库类型，4为直发；直发库存只查询、不释放
 * @param receivedQuantity 该实际入库实收明细数量
 * @param ownershipQuantity 本销售在该实收明细中保留的总数量，包含未冲销的已出库数量
 * @param effectiveAllocationQuantity 本销售有效分配数量，包含未冲销的已出库数量
 * @param guardedQuantity 其他尚未结束的库存操作临时锁定数量
 */
public record SaleChangeReceiptFact(
        Long sourceProductId,
        Integer entryType,
        Long entryId,
        Long entryProductId,
        Long receiptId,
        Integer warehouseType,
        BigDecimal receivedQuantity,
        BigDecimal ownershipQuantity,
        BigDecimal effectiveAllocationQuantity,
        BigDecimal guardedQuantity) {
}
