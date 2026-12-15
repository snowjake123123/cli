package com.huake.erp.wms.migration.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 历史销售退货单批次明细重建结果。
 *
 * @author kimi0614
 * @since 2026-10-08
 */
@Data
public class SaleReturnBatchRebuildResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 候选退货入库单数量。
     */
    private int candidateCount;

    /**
     * 成功重建的退货入库单 ID。
     */
    private List<Long> rebuiltEntryIds = new ArrayList<>();

    /**
     * 重建失败的单据与失败原因。
     */
    private List<String> failedEntryMessages = new ArrayList<>();

    /**
     * 跳过原因清单（源退货单无 SKU 行、WMS 无实收等）。
     */
    private List<String> skippedEntryMessages = new ArrayList<>();

    /**
     * 新增批次明细行数。
     */
    private int insertedBatchRowCount;

    /**
     * 回填批次溯源的入库产品行数。
     */
    private int updatedEntryProductCount;

    /**
     * 无实收而跳过的入库产品行数。
     */
    private int skippedProductCount;
}
