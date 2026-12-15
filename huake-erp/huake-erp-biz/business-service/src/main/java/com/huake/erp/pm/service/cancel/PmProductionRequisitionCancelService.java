package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.service.PmProductionRequisitionProcessService;
import com.huake.erp.pm.service.wms.ProductionRequisitionReverseService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产领料单逆向服务类
 *
 * @author heyangyang
 * @since 2025-07-24
 */
@Slf4j
@Service
public class PmProductionRequisitionCancelService extends ServiceImpl<PmProductionRequisitionMapper, PmProductionRequisition> {
    @Resource
    private ProductionRequisitionReverseService productionRequisitionReverseService;
    @Resource
    private PmProductionRequisitionProcessService pmProductionRequisitionProcessService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SagaCoordinatorService sagaService;

    /**
     * 获取生产领料单的制单人信息
     *
     * @param sourceOrderIds   源单id
     * @param excludeCompleted 是否排除已完成
     * @return
     */
    public Collection<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds, Boolean excludeCompleted) {
        log.info("PmProductionRequisitionCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<PmProductionRequisition> wrapper = new LambdaQueryWrapper<PmProductionRequisition>()
                .ne(PmProductionRequisition::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds);
        if (excludeCompleted) {
            wrapper.ne(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<PmProductionRequisition> entryBases = list(wrapper);
        if (CollUtil.isEmpty(entryBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = entryBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getRequisitionId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        return creatorVos;
    }

    /**
     * 生产领料单冻结
     *
     * @param sourceOrderIds 源单id集合
     */
    public void freezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmProductionRequisitionCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionRequisition> entryBases = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单冻结
        update(new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
    }

    /**
     * 生产领料单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIds) {
        log.info("PmProductionRequisitionCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmProductionRequisition> entryBases = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
    }

    /**
     * 生产领料单 作废/关闭
     *
     * @param sourceOrderIds  采购、生产订单ids
     * @param operateTypeEnum 操作类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        log.info("PmProductionRequisitionCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        // 已单独作废的领料单不再登记原动作8，避免整链作废重复占用成功操作号。
        LambdaQueryWrapper<PmProductionRequisition> queryWrapper = new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds)
                .ne(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue());

        // 关闭过滤已完成的单据
        if (operateTypeEnum.isClose()) {
            queryWrapper.ne(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<PmProductionRequisition> requisitionList = list(queryWrapper);
        if (CollUtil.isEmpty(requisitionList)) {
            return;
        }

        // 待审核的 取消审核
        List<Long> pendingIds = requisitionList.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmProductionRequisition::getRequisitionId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmProductionRequisition>()
                    .set(PmProductionRequisition::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmProductionRequisition::getRequisitionId, pendingIds));
        }
        // 作废事务内登记逆向 Saga（冲销出库 + 逆向成本 + 撤销拣货），提交后再派发 WMS。
        // 已确认口径对齐出运链 agree()：无审批流单据完成后 flowState=EMPTY，同样登记冲销；
        // 出库确认 Saga 仍在派发窗口时稳定阻断，避免逆向与确认竞争同一库存事实
        requisitionList.stream()
                .filter(item -> Boolean.TRUE.equals(PcsFlowStateEnum.agree(item.getFlowState())))
                .forEach(item -> {
                    if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(),
                            item.getRequisitionId())) {
                        throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
                    }
                    productionRequisitionReverseService.registerReverse(item);
                });

        List<Long> requisitionIds = requisitionList.stream().map(PmProductionRequisition::getRequisitionId).toList();
        update(new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmProductionRequisition::getRequisitionId, requisitionIds));
    }

    /**
     * 生产任务单撤回 生产领料单数据校验
     *
     * @param sourceOrderIds 源单id集合
     * @return true:存在已完成的单据 false: 不存在已完成的单据
     */
    public boolean checkRevoke(List<Long> sourceOrderIds) {
        List<PmProductionRequisition> requisitionList = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(requisitionList)) {
            return false;
        }
        return requisitionList.stream().anyMatch(entryBase ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(entryBase.getBillStatus()));
    }

    /**
     * 源单据撤销后的入库业务处理
     *
     * @param sourceOrderIds 源单据id集合
     */
    public void doRevoke(List<Long> sourceOrderIds) {
        List<PmProductionRequisition> requisitionList = list(new LambdaQueryWrapper<PmProductionRequisition>()
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds)
                .ne(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
        );
        if (CollUtil.isEmpty(requisitionList)) {
            return;
        }

        // 执行撤销
        for (PmProductionRequisition pmProductionRequisition : requisitionList) {
            if (!Objects.equals(pmProductionRequisition.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                continue;
            }
            // 待审核的 撤销审核
            BaseResult<Object> objectBaseResult = pmProductionRequisitionProcessService.cancelSubmitIgorePermission(pmProductionRequisition.getRequisitionId());
            if (!objectBaseResult.isSuccess()) {
                throw new ServiceException(objectBaseResult.errorCode());
            }
        }

        // 已确认（含无审批流 EMPTY 完成单）的领料单撤回前登记逆向 Saga（冲销出库 + 撤销拣货），
        // 与作废同口径：只改状态不冲销会留下无法回退的已出库库存事实
        requisitionList.stream()
                .filter(item -> Boolean.TRUE.equals(PcsFlowStateEnum.agree(item.getFlowState())))
                .forEach(item -> {
                    if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(),
                            item.getRequisitionId())) {
                        throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
                    }
                    productionRequisitionReverseService.registerReverse(item);
                });

        // 作废本单单据
        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmProductionRequisition::getSourceOrderId, sourceOrderIds);
        update(updateWrapper);
    }
}
