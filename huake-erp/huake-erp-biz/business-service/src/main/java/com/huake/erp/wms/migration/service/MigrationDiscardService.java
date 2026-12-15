package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.dao.BizSaleReturnProductBatchMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysWarehousePositionBarcodeService;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.MigrationDiscardBatchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * ERP 历史迁移 PONR 前废弃编排服务，废弃成功后物理清空迁移相关 13 表与位置条码初始化数据。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationDiscardService {

    @Resource
    private WmsMigrationBatchMapper batchMapper;
    @Resource
    private MigrationDigestService digestService;

    @Resource
    private MigrationLocalDiscardCleanupService localDiscardCleanupService;
    @Resource
    private MigrationWmsGateway wmsGateway;
    @Resource
    private SysWarehousePositionBarcodeService warehousePositionBarcodeService;
    @Resource
    private BizSaleReturnProductBatchMapper saleReturnProductBatchMapper;
    @Resource
    private WmsSaleReturnEntryProductMapper saleReturnEntryProductMapper;
    @Resource
    private WmsTransferOutProductDetailMapper transferOutDetailMapper;

    /**
     * 全量物理废弃全部迁移批次（无入参）。
     *
     * <p>不论批次状态：先调用 WMS 无参废弃（WMS 侧遍历其库内全部批次做全量物理删除，
     * 含目标事实回删与控制面清空），再对 ERP 库内每个本地批次执行本地清理与迁移 13 表物理清空；
     * 全部批次处理完后物理清空位置条码初始化数据（全租户），下次准备的条码补齐按
     * 当时的仓库/仓位编码全量重建。任一批次失败仅记录消息，不影响其余批次。</p>
     *
     * @return 废弃结果汇总
     */
    public MigrationDiscardBatchResult discard() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // WMS 侧一次调用即遍历其全部批次做全量物理删除。
        wmsGateway.discardAll();
        MigrationDiscardBatchResult result = new MigrationDiscardBatchResult();
        List<WmsMigrationBatch> batches = batchMapper.selectList(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getDeleteFlag, 0)
                .orderByAsc(WmsMigrationBatch::getCreateTime));
        result.setTotalCount(batches.size());
        for (WmsMigrationBatch batch : batches) {
            try {
                localDiscardCleanupService.cleanup(batch.getId());
                purgeMigrationTables(batch.getId());
                result.getDiscardedBatchIds().add(batch.getId());
                result.setSuccessCount(result.getSuccessCount() + 1);
            } catch (RuntimeException exception) {
                result.getFailedBatchMessages().add(batch.getId() + ":" + exception.getMessage());
                result.setFailedCount(result.getFailedCount() + 1);
            }
        }
        // 成本状态六表（池/层/游标/期间/回放任务/出库成本调整）无批次归属列，无法随批次循环
        // 清理（TX-099）：层为追加式，旧批次独有的幽灵供给层若残留会被未来 FIFO 出库消费
        // 读到导致定价错乱；清空失败必须整体失败，否则残留态会让下次重放叠加脏数据。
        purgeCostStateTables();
        // 重建衍生物清空（TX-047）：销售退货批次选择行、退货入库产品行溯源字段与调拨出库
        // 明细批次均为重建接口基于迁移生成的 WMS 批次身份写入的衍生物；迁移事实废弃后
        // 稳定键中的系统批次 ID 必然失效，残留会让下游提交报批次身份变更，且重建接口按
        // 数据条件幂等跳过已存在行、无法自动刷新，必须随废弃一并清理，供重跑全链路后重新重建。
        purgeRebuildDerivatives();
        // 条码表是准备阶段的全局初始化产物，废弃时一并清空才能消除编码变更后的旧编码残留；
        // 清空失败必须整体失败，否则残留条码会让下次补齐跳过、迁移条码门禁无法闭合。
        warehousePositionBarcodeService.purgeForMigrationDiscard();
        return result;
    }

    /**
     * 物理清空无批次归属的成本状态六表（TX-099）。
     *
     * <p>成本结转表 {@code wms_inventory_cost_settlement} 已按 {@code replay_batch_id}
     * 在批次循环内清理（cleanupMigrationEvidence），此处仅处理池/层/游标/期间/回放任务/
     * 出库成本调整：均无批次归属列，且当前历史迁移一次性场景下表内全部为迁移产物，
     * 全量清空后由下次成本重放按终态重建。</p>
     */
    private void purgeCostStateTables() {
        int pools = batchMapper.physicalDeleteAllCostPools();
        int layers = batchMapper.physicalDeleteAllCostLayers();
        int cursors = batchMapper.physicalDeleteAllCostCursors();
        int periods = batchMapper.physicalDeleteAllCostPeriods();
        int replayTasks = batchMapper.physicalDeleteAllCostReplayTasks();
        int adjustments = batchMapper.physicalDeleteAllOutboundCostAdjustments();
        log.info("迁移废弃成本状态表清空完成，pool={}，layer={}，cursor={}，period={}，replayTask={}，outboundAdjustment={}",
                pools, layers, cursors, periods, replayTasks, adjustments);
    }

    /**
     * 物理清空重建衍生物（TX-047）。
     *
     * <p>范围：销售退货批次选择行全表（迁移演练期表内全部为重建产物）、退货入库产品行
     * 批次溯源字段置空、调拨出库明细克隆行物理删除（同 line_key 保留最小 ID 原行）并
     * 置空批次号。三者均为重建接口基于迁移事实生成的数据，迁移事实废弃后批次身份失效，
     * 置空/清空后重建接口可按候选条件重新选中重建。</p>
     */
    private void purgeRebuildDerivatives() {
        int returnBatchRows = saleReturnProductBatchMapper.physicalDeleteAllRebuildRows();
        int entryProductRows = saleReturnEntryProductMapper.clearSourceBatchFieldsIgnoreTenant();
        int clonedRows = transferOutDetailMapper.physicalDeleteClonedRowsIgnoreTenant();
        int detailRows = transferOutDetailMapper.clearBatchFieldsIgnoreTenant();
        log.info("迁移废弃重建衍生物清理完成，退货批次行={}，入库溯源行={}，调拨克隆行={}，调拨批次行={}",
                returnBatchRows, entryProductRows, clonedRows, detailRows);
    }

    /**
     * 物理清理指定迁移批次的全部本地迁移数据。
     *
     * <p>顺序：先删来源分片、成本分片、迁移问题、单据仓位初始化和范围分片五类中间表；
     * 再按 {@code fallback_id} 关联回迁批次删除四张回迁子表，然后删除回迁批次行；
     * 历史批次明细与历史系统批次表已由本地清理阶段按 {@code initialization_no} 范围删除；
     * 最后物理删除迁移批次行本身，保证废弃后无本地迁移残留。</p>
     *
     * @param batchId 迁移批次 ID
     */
    private void purgeMigrationTables(Long batchId) {
        batchMapper.physicalDeleteSourceFragmentByBatchId(batchId);
        batchMapper.physicalDeleteCostFragmentByBatchId(batchId);
        batchMapper.physicalDeleteMigrationIssueByBatchId(batchId);
        batchMapper.physicalDeleteDocumentPositionInitByBatchId(batchId);
        batchMapper.physicalDeleteBatchScopeByBatchId(batchId);
        // 回迁隔离区四张子表仅通过 fallback_id 关联回迁批次，必须先于回迁批次行删除。
        batchMapper.physicalDeleteFallbackCheckpointByBatchId(batchId);
        batchMapper.physicalDeleteFallbackFragmentByBatchId(batchId);
        batchMapper.physicalDeleteFallbackIssueByBatchId(batchId);
        batchMapper.physicalDeleteFallbackObjectMapByBatchId(batchId);
        batchMapper.physicalDeleteFallbackBatchByBatchId(batchId);
        // 历史批次明细和历史系统批次表无迁移批次关联列，已在本地清理阶段
        // 按 initialization_no 批次范围删除；数据库禁止无条件全表删除，此处不再重复清空。
        // 最后物理删除迁移批次行本身。
        batchMapper.physicalDeleteMigrationBatchById(batchId);
    }
}
