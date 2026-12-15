package com.huake.erp.wms.migration.model;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * 单笔出库成本实际消费的 FIFO 成本层切片。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Getter
public class MigrationFifoConsumptionSlice {

    /**
     * 被消费的原 FIFO 成本层结转 ID。
     */
    private final long layerSettlementId;

    /**
     * 本切片消费或恢复数量。
     */
    private final BigDecimal quantity;

    /**
     * 本切片消费或恢复金额，币种为人民币。
     */
    private final BigDecimal amount;

    /**
     * 创建 FIFO 消费切片。
     *
     * @param layerSettlementId 被消费的成本层结转 ID
     * @param quantity          消费数量
     * @param amount            消费金额
     */
    public MigrationFifoConsumptionSlice(long layerSettlementId, BigDecimal quantity, BigDecimal amount) {
        this.layerSettlementId = layerSettlementId;
        this.quantity = quantity;
        this.amount = amount;
    }
}

