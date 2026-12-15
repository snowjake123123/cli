package com.huake.erp.wms.migration.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 待入库退货单上游销售退货单批次明细重建结果。
 *
 * @author kimi0614
 * @since 2026-10-09
 */
@Data
public class SaleReturnPendingEntryBatchRebuildResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 候选销售退货单数量。
     */
    private int candidateCount;

    /**
     * 成功重建的销售退货单 ID。
     */
    private List<Long> rebuiltOrderIds = new ArrayList<>();

    /**
     * 重建失败的单据与失败原因。
     */
    private List<String> failedOrderMessages = new ArrayList<>();

    /**
     * 新增批次明细行数。
     */
    private int insertedBatchRowCount;

    /**
     * 回填批次溯源字段的退货入库产品行数。
     */
    private int updatedEntryProductCount;

    /**
     * 无 WMS 候选批次而跳过的 SKU 数。
     */
    private int skippedSkuCount;
}
