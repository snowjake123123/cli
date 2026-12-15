package com.huake.erp.wms.migration.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单个历史成本事实的 FIFO/MWAM 双账结果状态。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
public class MigrationCostPairState {

    private final BigDecimal fifoAmount;

    private final BigDecimal mwamAmount;

    private final long originalFifoSettlementId;

    private final long originalMwamSettlementId;

    private final String currency;

    private final BigDecimal quantity;

    private final long fifoSettlementId;

    private final long mwamSettlementId;

    private final List<MigrationFifoConsumptionSlice> fifoSlices;

    /**
     * 创建双账结果状态。
     *
     * @param fifoAmount               FIFO 金额
     * @param mwamAmount               MWAM 金额
     * @param originalFifoSettlementId 原 FIFO 结转 ID
     * @param originalMwamSettlementId 原 MWAM 结转 ID
     * @param currency                 币种
     * @param quantity                 数量
     * @param fifoSettlementId         当前 FIFO 结转 ID
     * @param mwamSettlementId         当前 MWAM 结转 ID
     */
    public MigrationCostPairState(BigDecimal fifoAmount, BigDecimal mwamAmount,
                                  long originalFifoSettlementId, long originalMwamSettlementId,
                                  String currency, BigDecimal quantity, long fifoSettlementId,
                                  long mwamSettlementId) {
        this.fifoAmount = fifoAmount;
        this.mwamAmount = mwamAmount;
        this.originalFifoSettlementId = originalFifoSettlementId;
        this.originalMwamSettlementId = originalMwamSettlementId;
        this.currency = currency;
        this.quantity = quantity;
        this.fifoSettlementId = fifoSettlementId;
        this.mwamSettlementId = mwamSettlementId;
        this.fifoSlices = List.of();
    }

    /**
     * 创建包含 FIFO 消费证据的成本状态。
     *
     * @param fifoAmount               FIFO 金额
     * @param mwamAmount               MWAM 金额
     * @param originalFifoSettlementId 原 FIFO 结转 ID
     * @param originalMwamSettlementId 原 MWAM 结转 ID
     * @param currency                 币种
     * @param quantity                 数量
     * @param fifoSettlementId         当前 FIFO 结转 ID
     * @param mwamSettlementId         当前 MWAM 结转 ID
     * @param fifoSlices               FIFO 消费切片
     */
    public MigrationCostPairState(BigDecimal fifoAmount, BigDecimal mwamAmount,
                                  long originalFifoSettlementId, long originalMwamSettlementId,
                                  String currency, BigDecimal quantity, long fifoSettlementId,
                                  long mwamSettlementId, List<MigrationFifoConsumptionSlice> fifoSlices) {
        this.fifoAmount = fifoAmount;
        this.mwamAmount = mwamAmount;
        this.originalFifoSettlementId = originalFifoSettlementId;
        this.originalMwamSettlementId = originalMwamSettlementId;
        this.currency = currency;
        this.quantity = quantity;
        this.fifoSettlementId = fifoSettlementId;
        this.mwamSettlementId = mwamSettlementId;
        this.fifoSlices = fifoSlices == null ? List.of() : List.copyOf(fifoSlices);
    }
}

