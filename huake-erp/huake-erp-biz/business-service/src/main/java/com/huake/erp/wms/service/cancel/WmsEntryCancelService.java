package com.huake.erp.wms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.cancel.BizArrivalWarnCancelService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.service.EntryInboundSagaService;
import com.huake.erp.wms.service.EntryReverseFinishSagaHandler;
import com.huake.erp.wms.service.EntrySagaContext;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 入库单作废处理服务
 *
 * @author kimi
 * @since 2024-11-13
 **/
@Service
@Slf4j
public class WmsEntryCancelService extends ServiceImpl<WmsEntryBaseMapper, WmsEntryBase> {
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private WmsEntryRemoteService entryRemoteService;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;
    @Resource
    private WmsInQualityInspectionCancelService inQualityInspectionCancelService;
    @Resource
    private WmsSettlementCancelService settlementCancelService;
    @Resource
    private BizArrivalWarnCancelService bizArrivalWarnCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SagaCoordinatorService sagaService;

    /**
     * 根据采购、生产订单获取入库单制单人数据集合
     *
     * @param sourceOrderIds 采购、生产订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds, Boolean excludeCompleted) {
        log.info("WmsEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<WmsEntryBase> wrapper = new LambdaQueryWrapper<WmsEntryBase>()
                .ne(WmsEntryBase::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds);
        if (excludeCompleted) {
            wrapper.ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<WmsEntryBase> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = entryBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        // 调取物流结算单制单人方法
        Set<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).collect(Collectors.toSet());
        creatorVos.addAll(settlementCancelService.getOrderCreatorList(entryIds));
        return creatorVos;

    }

    /**
     * 作废校验：库存校验
     *
     * @param sourceOrderIds 采购、生产订单id集合
     */
    public void checkInv(Set<Long> sourceOrderIds) {
        log.info("WmsEntryCancelService::checkInv: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        settlementCancelService.checkOrderCancel(new HashSet<>(entryIds), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), BizOrderOperateTypeEnum.CANCEL);
    }

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("WmsEntryCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        //质检单
        inQualityInspectionCancelService.freezeOrder(entryIds);
        // 结算单
        settlementCancelService.freezeOrderWithBackward(CollUtil.newHashSet(entryIds));
        //入库通知单
        bizArrivalWarnCancelService.freezeOrder(CollUtil.newHashSet(entryIds));
    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("WmsEntryCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        for (WmsEntryBase entry : entryBases) {
            if (entry.getWmsGuardPrepareOperationId() != null && !entry.getWmsGuardPrepareOperationId().isBlank()) {
                entryRemoteService.cancelGuard(entryGuardCommand(entry));
                updateById(entry);
            }
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        //质检单
        inQualityInspectionCancelService.unFreezeOrder(entryIds);
        // 结算单
        settlementCancelService.unFreezeOrderWithBackward(CollUtil.newHashSet(entryIds));
        //入库通知单
        bizArrivalWarnCancelService.unFreezeOrder(CollUtil.newHashSet(entryIds));
    }

    /**
     * 入库单作废
     *
     * @param sourceOrderIds  采购、生产订单ids
     * @param operateTypeEnum 操作类型
     * @return 本次登记的入库冲销 Saga ID 集合
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> updateEntryCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        return updateEntryCancel(sourceOrderIds, operateTypeEnum, operateName, List.of());
    }

    /**
     * 入库单作废，带前置出运撤销 Saga 时冲销等待其完成再放行门禁准备。
     *
     * <p>销售订单作废会在同一事务里同时登记出运撤销（动作 40，内含取消分配动作 6）与入库冲销
     * Saga，并发派发时动作 18 可能先到 WMS，读到分配量未释放的瞬时事实被 51015 稳定拒绝。
     * 无出运撤销的链路（订单撤回、独立作废、关闭）传空集合，冲销结构不变。</p>
     *
     * @param sourceOrderIds  采购、生产订单ids
     * @param operateTypeEnum 操作类型
     * @param operateName     操作人名称
     * @param waitForSagaIds  需先完成的出运撤销 Saga ID 集合
     * @return 本次登记的入库冲销 Saga ID 集合，供下游在途关闭按前置等待排队
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> updateEntryCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName,
                                        Collection<Long> waitForSagaIds) {
        log.info("WmsEntryCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return List.of();
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return List.of();
        }
        // 确认 Saga 仍在派发窗口（审核已过、库存事实写入中）的非完成单禁止作废：
        // 静默作废后确认 Saga 成功会把库存写入已作废单据，冲销登记侧已有对称防护，此处补齐
        List<Long> confirmingIds = entryBases.stream()
                .filter(entry -> !Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsEntryBase::getEntryId).toList();
        if (!confirmingIds.isEmpty() && sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), confirmingIds)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        List<WmsEntryBase> completedEntries = entryBases.stream()
                .filter(entry -> Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();
        List<Long> reverseSagaIds = new ArrayList<>();
        for (WmsEntryBase entry : completedEntries) {
            List<WmsEntryProduct> products = entryProductService.getProductByOrderId(entry.getEntryId());
            // 作废事务内登记完整冲销 Saga（保护准备 -> 冲销入库 -> 门禁提交 -> ERP 收尾），
            // 动作 18 仅在事务提交后派发，避免本地回滚留下无主 WMS 锁量。
            EntrySagaContext sagaContext = new EntrySagaContext();
            sagaContext.setEntryId(entry.getEntryId());
            sagaContext.setBillCode(entry.getBillCode());
            sagaContext.setTenantId(entry.getTenantId());
            sagaContext.setOrgId(entry.getOrgId());
            sagaContext.setEntryBillType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
            sagaContext.setSourceBillType(entry.getSourceBillType());
            Long reverseSagaId = entryInboundSagaService.registerReverse(
                    new WmsEntryRemoteService.EntryReverseCommand(
                            entry, products, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                            // 冲销报文携带采购订单上下文：流水 businessBill 与正向入库确认同源（采购订单），
                            // 缺省时 sourceBill 兜底为入库单导致逆向流水业务单据错层（TX-161）
                            entryRemoteService.purchaseSourceContext(entry, products)),
                    new WmsEntryRemoteService.EntryGuardCommand(
                            entry, products, BizSourceBillTypeEnum.ENTRY_SHEET.getValue()),
                    sagaContext, EntryReverseFinishSagaHandler.HANDLER_KEY, waitForSagaIds);
            if (reverseSagaId != null) {
                reverseSagaIds.add(reverseSagaId);
            }
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsEntryBase::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsEntryBase::getEntryId, pendingIds));
        }
        //入库单作废
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        //入库质检单作废
        inQualityInspectionCancelService.cancelOrder(entryIds);
        // 结算单
        settlementCancelService.cancelOrder(CollUtil.newHashSet(entryIds), operateTypeEnum, operateName);
        //入库通知单
        bizArrivalWarnCancelService.cancelOrder(CollUtil.newHashSet(entryIds), operateTypeEnum);
        return reverseSagaIds;
    }


    private WmsEntryRemoteService.EntryGuardCommand entryGuardCommand(WmsEntryBase entry) {
        List<WmsEntryProduct> products = entryProductService.getProductByOrderId(entry.getEntryId());
        return new WmsEntryRemoteService.EntryGuardCommand(
                entry, products, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
    }

    public boolean checkRevoke(List<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return false;
        }
        boolean completedEntryBase = entryBases.stream().anyMatch(entryBase ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(entryBase.getBillStatus()));
        if (completedEntryBase) {
            return true;
        }
        Set<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).collect(Collectors.toSet());
        // 校验物流结算单状态
        return settlementCancelService.checkRevoke(entryIds, operateTypeEnum);
    }

    /**
     * 根据采购获取未完成以及执行中入库单制单人数据集合（关闭调用）
     *
     * @param sourceOrderIds 采购、生产订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getCloseSourceOrderCreatorList(Set<Long> sourceOrderIds) {
        log.info("WmsEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<WmsEntryBase> wrapper = new LambdaQueryWrapper<WmsEntryBase>()
                .ne(WmsEntryBase::getCreateBy, CommonConstants.SYSTEM_BY)
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds)
                .eq(WmsEntryBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<WmsEntryBase> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = entryBases.stream().filter(v -> !BizOrderStatusEnum.COMPLETED.getValue().equals(v.getBillStatus())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        // 调取物流结算单制单人方法
        Set<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).collect(Collectors.toSet());
        creatorVos.addAll(settlementCancelService.getOrderCreatorByClose(entryIds));
        return creatorVos;
    }

    /**
     * 源单据关闭后的入库业务处理
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        log.info("源单据关闭后的入库业务处理 sourceOrderIds = {} operateTypeEnum = {}", sourceOrderIds, operateTypeEnum.getOperateType());
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 确认 Saga 仍在派发窗口的非完成单同样禁止关闭作废，与作废路径对称防护
        List<Long> confirmingIds = entryBases.stream()
                .filter(entry -> !Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsEntryBase::getEntryId).toList();
        if (!confirmingIds.isEmpty() && sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), confirmingIds)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsEntryBase::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsEntryBase::getEntryId, pendingIds));
        }
        //入库单作废
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));

        // 入库质检单
        List<Long> todoIds = entryBases.stream()
                .filter(item -> !Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsEntryBase::getEntryId).toList();
        //未完成、执行中入库单的的检验单走作废逻辑
        inQualityInspectionCancelService.cancelOrder(todoIds);

        // 物流结算单
        Set<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).collect(Collectors.toSet());
        settlementCancelService.cancelOrder(entryIds, operateTypeEnum, operateName);
    }

    public void checkOrderCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        Set<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).collect(Collectors.toSet());
        settlementCancelService.checkOrderCancel(entryIds, BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), operateTypeEnum);
    }

}
