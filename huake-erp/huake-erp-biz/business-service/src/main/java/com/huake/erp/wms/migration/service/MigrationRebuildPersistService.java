package com.huake.erp.wms.migration.service;

import com.huake.erp.business.dao.BizSaleReturnProductBatchMapper;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.dao.WmsTransferInProductDetailMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 迁移批次重建落库事务服务（TX-048）。
 *
 * <p>各重建接口均为"多步落库"：销售退货为批次行插入 + 入库产品行溯源回填两步，调拨出库为
 * 原行更新 + 克隆行插入 + 下游落位草稿删除三步。历史上各步独立执行无事务包裹，后步失败时
 * 前步已落库，形成半完成态；重建扫描按数据缺失判定候选，无法覆盖半完成单，只能人工修数。
 * 本服务把每个重建动作的多步落库收进同一事务保证原子性，任一步失败整体回滚。</p>
 *
 * @author kimi0614
 * @since 2026-10-09
 */
@Slf4j
@Service
public class MigrationRebuildPersistService {

    @Resource
    private BizSaleReturnProductBatchMapper saleReturnProductBatchMapper;
    @Resource
    private WmsSaleReturnEntryProductMapper saleReturnEntryProductMapper;
    @Resource
    private WmsTransferOutProductDetailMapper transferOutDetailMapper;
    @Resource
    private WmsTransferInProductDetailMapper transferInProductDetailMapper;

    /**
     * 同一事务内落库销售退货批次明细重建行并回填入库产品行溯源字段。
     *
     * <p>供阶段一（已完成入库单）与阶段二（待入库上游退货单）重建共用；跨租户迁移专用，
     * 租户以行数据为准。调用方需保证批次行已预生成主键且溯源行的
     * source_sale_return_product_batch_id 指向本次插入的批次行。</p>
     *
     * @param batchRows           批次明细重建行
     * @param entryProductUpdates 入库产品行溯源回填行
     * @param operatorId          操作人 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void persistSaleReturnBatchRows(List<BizSaleReturnProductBatch> batchRows,
                                           List<WmsSaleReturnEntryProduct> entryProductUpdates,
                                           Long operatorId) {
        // 1. 批次明细行批量插入（跨租户迁移专用方法）
        if (!batchRows.isEmpty()) {
            saleReturnProductBatchMapper.insertRebuildRows(batchRows);
        }
        // 2. 入库产品行溯源字段批量回填，失败时连同步骤 1 一并回滚
        if (!entryProductUpdates.isEmpty()) {
            saleReturnEntryProductMapper.updateSourceBatchFieldsIgnoreTenant(entryProductUpdates,
                    operatorId);
        }
        log.info("销售退货批次重建落库事务完成，批次行={}，溯源回填={}", batchRows.size(),
                entryProductUpdates.size());
    }

    /**
     * 同一事务内落库调拨出库明细重建数据：原行批量更新 + 克隆行批量插入 + 下游落位草稿删除。
     *
     * <p>三步任一失败整体回滚，避免"原行已改批次而克隆行缺失/草稿残留旧引用"的半完成态；
     * 跨租户迁移专用方法，租户以行数据为准。</p>
     *
     * @param updatedRows            原地更新的明细行（首批组）
     * @param clonedRows             克隆新增的明细行（多余批次组）
     * @param draftRemovalInOrderIds 需删除落位草稿的下游调拨入库单 ID 集合
     * @return 删除的落位草稿行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int persistTransferOutDetailRows(List<WmsTransferOutProductDetail> updatedRows,
                                            List<WmsTransferOutProductDetail> clonedRows,
                                            List<Long> draftRemovalInOrderIds) {
        // 1. 原行批量更新（首批组写入仓库/仓位/批次）
        if (!updatedRows.isEmpty()) {
            transferOutDetailMapper.updateRebuildRows(updatedRows);
        }
        // 2. 克隆行批量插入，失败时连同步骤 1 一并回滚
        if (!clonedRows.isEmpty()) {
            transferOutDetailMapper.insertRebuildRows(clonedRows);
        }
        // 3. 删除未完成下游调拨入库单的落位草稿：草稿引用旧出库明细行的批次语义已失效
        int deletedPlacements = 0;
        if (draftRemovalInOrderIds != null && !draftRemovalInOrderIds.isEmpty()) {
            deletedPlacements = transferInProductDetailMapper.deletePlacementsByOrderIds(draftRemovalInOrderIds);
        }
        log.info("调拨出库明细重建落库事务完成，原行更新={}，克隆行={}，草稿删除={}",
                updatedRows.size(), clonedRows.size(), deletedPlacements);
        return deletedPlacements;
    }
}
