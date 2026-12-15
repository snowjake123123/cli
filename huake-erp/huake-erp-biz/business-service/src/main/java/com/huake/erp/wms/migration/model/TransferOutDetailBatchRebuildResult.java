package com.huake.erp.wms.migration.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 历史调拨出库单仓位批次明细重建结果。
 *
 * @author kimi0614
 * @since 2026-10-08
 */
@Data
public class TransferOutDetailBatchRebuildResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 候选调拨出库单数量（状态执行中/已完成且存在空批次明细行）。
     */
    private int candidateOrderCount;

    /**
     * 成功重建的单据 ID。
     */
    private List<Long> rebuiltOrderIds = new ArrayList<>();

    /**
     * 重建失败的单据与失败原因。
     */
    private List<String> failedOrderMessages = new ArrayList<>();

    /**
     * 原地更新的明细行数（每行承载首个批次组）。
     */
    private int updatedRowCount;

    /**
     * 克隆新增的明细行数（第二批次组起）。
     */
    private int clonedRowCount;

    /**
     * WMS 无分配而保留原样的明细行数。
     */
    private int skippedRowCount;

    /**
     * 删除的未完成下游调拨入库单落位草稿行数。
     */
    private int deletedPlacementCount;
}
