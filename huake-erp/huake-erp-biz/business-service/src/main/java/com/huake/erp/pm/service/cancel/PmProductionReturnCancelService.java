package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmProductionReturnEntryMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.pm.service.PmProductionReturnEntryMaterialService;
import com.huake.erp.pm.service.PmProductionReturnEntryProductService;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryRemoteService;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryRemoteStateService;
import com.huake.erp.wms.api.dto.InboundReceiptReverseReqDto;
import com.huake.erp.wms.api.dto.OperationGuardCommitReqDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.service.EntryInboundSagaService;
import com.huake.erp.wms.service.EntrySagaContext;
import com.huake.erp.wms.service.ProductionReturnReverseFinishSagaHandler;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 退料入库单作废处理服务
 *
 * @author kimi
 * @since 2025-07-29
 **/
@Service
@Slf4j
public class PmProductionReturnCancelService extends ServiceImpl<PmProductionReturnEntryMapper, PmProductionReturnEntry>
        implements IService<PmProductionReturnEntry> {
    @Resource
    private PmProductionReturnEntryProductService pmProductionReturnEntryProductService;
    @Resource
    private PmProductionReturnEntryRemoteService pmProductionReturnEntryRemoteService;
    @Resource
    private PmProductionReturnEntryRemoteStateService pmProductionReturnEntryRemoteStateService;
    @Resource
    private PmProductionReturnEntryMaterialService pmProductionReturnEntryMaterialService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;

    /**
     * 根据生产订单获取入库单制单人数据集合
     *
     * @param sourceOrderIds 生产订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds, Boolean excludeCompleted) {
        log.info("PmProductionReturnEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<PmProductionReturnEntry> wrapper = new LambdaQueryWrapper<PmProductionReturnEntry>()
                .ne(PmProductionReturnEntry::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds);
        if (excludeCompleted) {
            wrapper.ne(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<PmProductionReturnEntry> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        return entryBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());

    }

    /**
     * 作废校验：库存校验
     *
     * @param sourceOrderIds 采购、生产订单id集合
     */
    public void checkInv(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::checkInv: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // WMS 的 prepareGuard 会原子校验库存是否仍可保护；不再读取旧 wms_inv_* 表。
    }

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .set(PmProductionReturnEntry::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        for (PmProductionReturnEntry entry : entryBases) {
            if (entry.getWmsGuardPrepareOperationId() == null || entry.getWmsGuardPrepareOperationId().isBlank()) {
                continue;
            }
            pmProductionReturnEntryRemoteService.cancelGuard(entry);
            pmProductionReturnEntryRemoteStateService.clearGuardOperation(entry.getEntryId());
            update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getOrderFreezeStatus, Boolean.FALSE)
                    .eq(PmProductionReturnEntry::getEntryId, entry.getEntryId()));
        }
    }

    /**
     * 入库单作废
     *
     * @param sourceOrderIds 采购、生产订单ids
     * @param waitForSagaIds 需先完成的出运撤销 Saga ID 集合；为空表示无前置
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Set<Long> sourceOrderIds, Collection<Long> waitForSagaIds) {
        log.info("PmProductionReturnEntryCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmProductionReturnEntry::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmProductionReturnEntry::getEntryId, pendingIds));
        }
        for (PmProductionReturnEntry entry : entryBases) {
            if (!Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                        .set(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                        .eq(PmProductionReturnEntry::getEntryId, entry.getEntryId()));
                continue;
            }
            List<PmProductionReturnEntryProduct> products = pmProductionReturnEntryProductService
                    .getEntryProductList(entry.getEntryId());
            pmProductionReturnEntryMaterialService.lockSourceMaterialRows(entry, products);
            if (entry.getWmsGuardPrepareOperationId() == null || entry.getWmsGuardPrepareOperationId().isBlank()) {
                entry.setWmsGuardPrepareOperationId(pmProductionReturnEntryRemoteService.guardPrepareOperationId(entry));
            }
            entry.setWmsReverseOperationId(pmProductionReturnEntryRemoteStateService
                    .prepareReverseOperation(entry.getEntryId()));
            // 先冻结完整 Saga 报文，再回退来源物料累计退料量并作废 ERP 单据；事务提交后依次执行
            // 保护准备、WMS 冲销、门禁提交和 ERP 收尾，动作 18 不再产生无主锁量。
            pmProductionReturnEntryMaterialService.adjust(entry, products, BigDecimal.ONE.negate());
            boolean cancelled = update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .eq(PmProductionReturnEntry::getEntryId, entry.getEntryId())
                    .eq(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
            if (!cancelled) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, entry.getBillCode());
            }
            WarehouseOperationReqDto<OperationGuardPrepareReqDto> guardPrepareRequest =
                    pmProductionReturnEntryRemoteService.prepareGuardRequest(entry, products);
            WarehouseOperationReqDto<InboundReceiptReverseReqDto> reverseRequest =
                    pmProductionReturnEntryRemoteService.prepareReverse(entry, products);
            WarehouseOperationReqDto<OperationGuardCommitReqDto> guardCommitRequest =
                    pmProductionReturnEntryRemoteService.prepareGuardCommit(entry);
            WarehouseOperationReqDto<?> guardCancelRequest =
                    pmProductionReturnEntryRemoteService.prepareGuardCancel(entry);
            entryInboundSagaService.registerPreparedReverse(guardPrepareRequest, reverseRequest, guardCommitRequest,
                    guardCancelRequest, returnSagaContext(entry),
                    ProductionReturnReverseFinishSagaHandler.HANDLER_KEY, waitForSagaIds);
        }
    }

    /**
     * 组装退料入库单冲销 Saga 冻结上下文。
     */
    private EntrySagaContext returnSagaContext(PmProductionReturnEntry entry) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(entry.getEntryId());
        context.setBillCode(entry.getBillCode());
        context.setTenantId(entry.getTenantId());
        context.setOrgId(entry.getOrgId());
        context.setEntryBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        context.setSourceBillType(entry.getSourceBillType());
        return context;
    }

    public boolean checkRevoke(List<Long> sourceOrderIds) {
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return false;
        }
        return entryBases.stream().anyMatch(entryBase ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(entryBase.getBillStatus()));
    }

    /**
     * 根据生产订单获取未完成以及执行中入库单制单人数据集合（关闭调用）
     *
     * @param sourceOrderIds 采购、生产订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getCloseSourceOrderCreatorList(Set<Long> sourceOrderIds) {
        log.info("PmProductionReturnEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmProductionReturnEntry> wrapper = new LambdaQueryWrapper<PmProductionReturnEntry>()
                .ne(PmProductionReturnEntry::getCreateBy, CommonConstants.SYSTEM_BY)
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds)
                .eq(PmProductionReturnEntry::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<PmProductionReturnEntry> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        return entryBases.stream().filter(v -> !BizOrderStatusEnum.COMPLETED.getValue().equals(v.getBillStatus())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    /**
     * 源单据关闭后的入库业务处理
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        log.info("源单据关闭后的入库业务处理 sourceOrderIds = {} operateTypeEnum = {}", sourceOrderIds, operateTypeEnum.getOperateType());
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionReturnEntry> entryBases = list(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmProductionReturnEntry::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmProductionReturnEntry::getEntryId, pendingIds));
        }
        //入库单作废
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .set(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(PmProductionReturnEntry::getSourceBillId, sourceOrderIds));
    }

    /**
     * 源单据撤销后的入库业务处理
     *
     * @param sourceOrderIds 源单据id集合
     */
    public void doRevoke(List<Long> sourceOrderIds) {

    }
}
