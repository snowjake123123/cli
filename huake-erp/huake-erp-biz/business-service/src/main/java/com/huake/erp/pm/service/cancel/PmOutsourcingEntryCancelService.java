package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.cancel.BizArrivalWarnCancelService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.wms.EntryCancelCheckCommand;
import com.huake.erp.pm.service.wms.EntryCancelInventoryQueryService;
import com.huake.erp.pm.service.wms.PmEntryRemoteAdapterService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.wms.service.cancel.WmsInQualityInspectionCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产入库单作废处理服务
 *
 * @author kimi
 * @since 2025-07-29
 **/
@Service
@Slf4j
public class PmOutsourcingEntryCancelService extends ServiceImpl<PmOutsourcingEntryMapper, PmOutsourcingEntry>
        implements IService<PmOutsourcingEntry> {
    @Resource
    private WmsInQualityInspectionCancelService inQualityInspectionCancelService;
    @Resource
    private BizArrivalWarnCancelService bizArrivalWarnCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PmOutsourcingEntryProductService entryProductService;
    @Resource
    private PmEntryRemoteAdapterService entryRemoteAdapterService;
    @Resource
    private EntryCancelInventoryQueryService entryCancelInventoryQueryService;
    @Resource
    private SagaCoordinatorService sagaService;

    /**
     * 根据生产订单获取入库单制单人数据集合
     *
     * @param sourceOrderIds 生产订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds, Boolean excludeCompleted) {
        log.info("PmOutsourcingEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<PmOutsourcingEntry> wrapper = new LambdaQueryWrapper<PmOutsourcingEntry>()
                .ne(PmOutsourcingEntry::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds);
        if (excludeCompleted) {
            wrapper.ne(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<PmOutsourcingEntry> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        return entryBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());

    }

    /**
     * 作废校验：库存校验
     *
     * @param command 作废校验参数
     */
    public void checkInv(EntryCancelCheckCommand command) {
        Set<Long> sourceOrderIds = command.sourceOrderIds();
        log.info("PmOutsourcingEntryCancelService::checkInv: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds)
                .eq(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        for (PmOutsourcingEntry entry : entryBases) {
            List<PmOutsourcingEntryProduct> products = entryProductService.getPdList(entry.getEntryId());
            entryCancelInventoryQueryService.check(new EntryCancelInventoryQueryService.EntryInventoryCheckContext(
                    entry.getOrgId(), BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), entry.getEntryId(),
                    entry.getBillCode(), entry.getPreparedBy(), products.stream()
                    .map(product -> new EntryCancelInventoryQueryService.EntryProductCheckItem(
                            product.getId(), product.getEntryCount())).toList(), command));
        }
    }

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmOutsourcingEntryCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        //质检单
        inQualityInspectionCancelService.freezeOrder(entryIds);
        //入库通知单
        bizArrivalWarnCancelService.freezeOrder(CollUtil.newHashSet(entryIds));
    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、委外订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmOutsourcingEntryCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        for (PmOutsourcingEntry entry : entryBases) {
            if (entry.getWmsGuardPrepareOperationId() != null && !entry.getWmsGuardPrepareOperationId().isBlank()) {
                entryRemoteAdapterService.cancelOutsourcingGuard(entry, entryProductService.getPdList(entry.getEntryId()));
                updateById(entry);
            }
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        //质检单
        inQualityInspectionCancelService.unFreezeOrder(entryIds);
        //入库通知单
        bizArrivalWarnCancelService.unFreezeOrder(CollUtil.newHashSet(entryIds));
    }

    /**
     * 入库单作废，带前置出运撤销 Saga 时冲销等待其完成再放行门禁准备。
     *
     * <p>销售订单作废会在同一事务里同时登记出运撤销（动作 40，内含取消分配动作 6）与入库冲销
     * Saga，并发派发时动作 18 可能先到 WMS，读到分配量未释放的瞬时事实被 51015 稳定拒绝。
     * 无出运撤销的链路（订单撤回、独立作废、关闭）传空集合，冲销结构不变。</p>
     *
     * @param sourceOrderIds  采购、委外订单ids
     * @param operateTypeEnum 操作类型
     * @param waitForSagaIds  需先完成的出运撤销 Saga ID 集合
     * @return 委外订单 id -> 该单登记的入库冲销 Saga ID 集合，供上游按单延后在途关闭至冲销收尾补登；
     * 整批汇总会让无入库冲销的委外订单一起跳过关闭，其未实存在途将永久虚挂
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<Long, List<Long>> doCancelOrder(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum,
                                               Collection<Long> waitForSagaIds) {
        log.info("PmOutsourcingEntryCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Map.of();
        }
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return Map.of();
        }
        // 确认 Saga 仍在派发窗口（审核已过、库存事实写入中）的非完成单禁止作废：
        // 静默作废后确认 Saga 成功会把库存写入已作废单据，与冲销登记侧的对称防护补齐
        List<Long> confirmingIds = entryBases.stream()
                .filter(entry -> !Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(PmOutsourcingEntry::getEntryId).toList();
        if (!confirmingIds.isEmpty() && sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), confirmingIds)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        List<PmOutsourcingEntry> completedEntries = entryBases.stream()
                .filter(entry -> Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())).toList();
        Map<Long, List<Long>> reverseSagaIdMap = new HashMap<>();
        for (PmOutsourcingEntry entry : completedEntries) {
            List<PmOutsourcingEntryProduct> products = entryProductService.getPdList(entry.getEntryId());
            // 完整冲销 Saga 在本地事务提交后依次执行保护准备、冲销、门禁提交和 ERP 收尾。
            // 动作 18 不再同步远调，避免本地回滚留下无主锁量。
            Long reverseSagaId = entryRemoteAdapterService.registerReverseOutsourcing(entry, products, waitForSagaIds);
            if (Objects.nonNull(reverseSagaId)) {
                reverseSagaIdMap.computeIfAbsent(entry.getSourceBillId(), k -> new ArrayList<>()).add(reverseSagaId);
            }
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingEntry::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                    .set(PmOutsourcingEntry::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingEntry::getEntryId, pendingIds));
        }
        //入库单作废
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        List<Long> entryIds = entryBases.stream().map(PmOutsourcingEntry::getEntryId).toList();
        //入库质检单作废
        inQualityInspectionCancelService.cancelOrder(entryIds);
        //入库通知单
        bizArrivalWarnCancelService.cancelOrder(CollUtil.newHashSet(entryIds), operateTypeEnum);
        return reverseSagaIdMap;
    }

    public boolean checkRevoke(List<Long> sourceOrderIds) {
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return false;
        }
        return entryBases.stream().anyMatch(entryBase ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(entryBase.getBillStatus()));
    }

    /**
     * 根据委外订单获取未完成以及执行中入库单制单人数据集合（关闭调用）
     *
     * @param sourceOrderIds 采购、委外订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getCloseSourceOrderCreatorList(Set<Long> sourceOrderIds) {
        log.info("PmOutsourcingEntryCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingEntry> wrapper = new LambdaQueryWrapper<PmOutsourcingEntry>()
                .ne(PmOutsourcingEntry::getCreateBy, CommonConstants.SYSTEM_BY)
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds)
                .eq(PmOutsourcingEntry::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<PmOutsourcingEntry> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        return entryBases.stream().filter(v -> !BizOrderStatusEnum.COMPLETED.getValue().equals(v.getBillStatus())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getEntryId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue());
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
        List<PmOutsourcingEntry> entryBases = list(new LambdaQueryWrapper<PmOutsourcingEntry>()
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingEntry::getEntryId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                    .set(PmOutsourcingEntry::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingEntry::getEntryId, pendingIds));
        }
        //入库单作废
        update(new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .set(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(PmOutsourcingEntry::getSourceBillId, sourceOrderIds));

        // 入库质检单
        List<Long> todoIds = entryBases.stream()
                .filter(item -> !Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(PmOutsourcingEntry::getEntryId).toList();
        //未完成、执行中入库单的的检验单走作废逻辑
        inQualityInspectionCancelService.cancelOrder(todoIds);
    }

    /**
     * 源单据撤销后的入库业务处理
     *
     * @param sourceOrderIds 源单据id集合
     */
    public void doRevoke(List<Long> sourceOrderIds) {

    }
}
