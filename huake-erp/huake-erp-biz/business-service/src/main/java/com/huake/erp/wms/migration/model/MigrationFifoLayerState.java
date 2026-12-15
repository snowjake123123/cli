package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 历史成本回放中的 FIFO 层状态。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationFifoLayerState {

    private long settlementId;

    private BigDecimal quantity;

    private BigDecimal amount;

    /**
     * 创建 FIFO 层状态。
     *
     * @param quantity 层数量
     * @param amount   层金额
     */
    public MigrationFifoLayerState(BigDecimal quantity, BigDecimal amount) {
        this.quantity = quantity;
        this.amount = amount;
    }

    /**
     * 创建带原始结转引用的 FIFO 层状态。
     *
     * @param settlementId 原 FIFO 结转 ID
     * @param quantity     层数量
     * @param amount       层金额
     */
    public MigrationFifoLayerState(long settlementId, BigDecimal quantity, BigDecimal amount) {
        this.settlementId = settlementId;
        this.quantity = quantity;
        this.amount = amount;
    }

    /**
     * 按本层当前单位成本消费数量。
     *
     * @param used  消费数量
     * @param scale 金额精度
     * @return 消费金额
     */
    public BigDecimal consume(BigDecimal used, int scale) {
        BigDecimal usedAmount = amount.multiply(used).divide(quantity, scale, RoundingMode.HALF_UP);
        amount = amount.subtract(usedAmount);
        return usedAmount;
    }
}

