package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.service.FmsExpenseApplyItemService;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.hr.service.attendance.HrAttTravelExpenseLinkService;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 费用报销单作废服务类
 *
 * @author lw
 * @since 2024-11-13
 */
@Service
@Slf4j
public class FmsExpenseApplyCancelService extends ServiceImpl<FmsExpenseApplyMapper, FmsExpenseApply> {
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsPaymentBillCancelService paymentBillCancelService;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;
    @Resource
    private FmsInputInvoiceCancelService inputInvoiceCancelService;
    @Resource
    private HrAttTravelExpenseLinkService travelExpenseLinkService;

    /**
     * 根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds, Boolean excludeCompleted) {
        log.info("FmsExpenseApplyCancelService::getOrderCreatorList: {}", parentOrderIds);
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        if (CollUtil.isEmpty(parentOrderIds)) {
            return creatorVos;
        }
        Set<Long> expenseApplyIds = getExpenseApplyIds(parentOrderIds);
        List<FmsExpenseApply> expenseApplies = getExpenseApplyList(expenseApplyIds);
        if (CollUtil.isEmpty(expenseApplies)) {
            return creatorVos;
        }
        for (FmsExpenseApply expenseApply : expenseApplies) {
            if (excludeCompleted && Objects.equals(expenseApply.getApplyStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                continue;
            }
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(expenseApply.getApplyId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
            bizOrderCreatorVo.setOrderCode(expenseApply.getApplyCode());
            bizOrderCreatorVo.setCreateBy(expenseApply.getCreateBy());
            bizOrderCreatorVo.setCreateName(expenseApply.getCreateName());
            creatorVos.add(bizOrderCreatorVo);
        }
        // 关联的付款单的创建人
        List<BizOrderCreatorVO> orderCreatorList = paymentBillCancelService.getOrderCreatorList(expenseApplyIds, excludeCompleted);
        if (CollUtil.isNotEmpty(orderCreatorList)) {
            creatorVos.addAll(orderCreatorList);
        }
        return creatorVos;
    }

    /**
     * 校验单据是否可作废/关闭
     *
     * @param sourceOrderIds  上游订单id集合
     * @param sourceOrderType 上游订单类型
     * @param operateTypeEnum 操作类型
     */
    public void checkOrderCancel(Set<Long> sourceOrderIds, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum) throws ServiceException {
        // 费用报销
        Set<Long> expenseApplyIds = getExpenseApplyIds(sourceOrderIds);
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return;
        }
        List<FmsExpenseApply> expenseApplies = getExpenseApplyList(expenseApplyIds);
        checkIsFreeze(expenseApplies, operateTypeEnum);
        // 如果付款单存在多个原单，则不允许作废
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
            Boolean result = hasMergedOrder(sourceOrderIds);
            if (Boolean.TRUE.equals(result)) {
                throw new ServiceException(FmsErrorCode.E70851);
            }
        }

        // 校验付款单
        paymentBillCancelService.checkOrderCancel(expenseApplyIds, operateTypeEnum);
    }

    private Boolean hasMergedOrder(Set<Long> parentOrderIds) {
        // 获取到源单对应的关联订单
        List<FmsExpenseApplyItem> relationExpenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(relationExpenseApplyItems)) {
            return false;
        }
        // 获取关联单据对应的费用报销单id
        List<Long> applyOrderIds = relationExpenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).toList();
        // 获取关联单据对应的费用报销单id下所有的开票明细
        List<FmsExpenseApplyItem> fmsExpenseApplies = expenseApplyItemService
                .list(new LambdaQueryWrapper<FmsExpenseApplyItem>().in(FmsExpenseApplyItem::getApplyId, applyOrderIds));
        Map<Long, List<FmsExpenseApplyItem>> map = fmsExpenseApplies.stream()
                .collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        return map.values().stream().anyMatch(list -> list.size() > 1);
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("FmsExpenseApplyCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        Set<Long> expenseApplyIds = getExpenseApplyIds(parentOrderIds);
        List<FmsExpenseApply> expenseApplies = getExpenseApplyList(expenseApplyIds);
        if (CollUtil.isEmpty(expenseApplies)) {
            return;
        }
        // 费用报销单冻结
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsExpenseApply::getApplyId, expenseApplyIds));
        // 关联的付款单解除冻结
        paymentBillCancelService.freezeOrder(expenseApplyIds);
        inputInvoiceCancelService.freezeOrder(expenseApplyIds, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("FmsExpenseApplyCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<FmsExpenseApplyItem> expenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(expenseApplyItems)) {
            return;
        }
        Set<Long> unFreezeExpenseApplyBillIds = doUnFreezeOrder(expenseApplyItems);
        // 关联的付款单解除冻结
        paymentBillCancelService.unFreezeOrder(unFreezeExpenseApplyBillIds);
        inputInvoiceCancelService.unFreezeOrder(unFreezeExpenseApplyBillIds, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
    }

    /**
     * 解冻费用报销单及付款单
     *
     * @param expenseApplyItems 费用报销单报销明细集合
     */
    public Set<Long> doUnFreezeOrder(List<FmsExpenseApplyItem> expenseApplyItems) {
        Set<Long> itmIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getItemId).collect(Collectors.toSet());
        // 费用报销单的明细解冻
        expenseApplyItemService.update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                .set(FmsExpenseApplyItem::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsExpenseApplyItem::getItemId, itmIds));
        Set<Long> expenseApplyIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).collect(Collectors.toSet());
        // 查询冻结中的关联订单
        List<FmsExpenseApplyItem> freezeApplyItems = expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getApplyId, expenseApplyIds)
                .eq(FmsExpenseApplyItem::getOrderFreezeStatus, Boolean.TRUE));
        // 将冻结中的关联订单从总的集合中移除
        if (CollUtil.isNotEmpty(freezeApplyItems)) {
            for (FmsExpenseApplyItem freezeApplyItem : freezeApplyItems) {
                expenseApplyIds.remove(freezeApplyItem.getApplyId());
            }
        }
        // 如果没有需要解冻的订单，则直接返回
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return Collections.emptySet();
        }
        // 费用报销单解除冻结
        update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsExpenseApply::getApplyId, expenseApplyIds));
        return expenseApplyIds;
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds, BizOrderOperateTypeEnum operateType) {
        log.info("FmsExpenseApplyCancelService::updateEntryCancel: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        // 查询上游关联的费用报销单的明细
        List<FmsExpenseApplyItem> cancelExpenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(cancelExpenseApplyItems)) {
            return;
        }
        // 作废并获取关联订单对应的付款申请单
        List<FmsPaymentBillCancelAmountVo> paymentBillCancelAmountVos = doCancelOrder(cancelExpenseApplyItems, operateType);
        if (CollUtil.isNotEmpty(paymentBillCancelAmountVos)) {
            // 付款单作废
            paymentBillCancelService.cancelOrder(paymentBillCancelAmountVos, operateType, parentOrderIds);
        }
    }

    /**
     * 执行作废费用报销单
     *
     * @param cancelExpenseApplyItems 作废的关联订单
     * @param operateType             操作类型
     * @return {@link List }<{@link FmsPaymentBillCancelAmountVo }>
     */
    public List<FmsPaymentBillCancelAmountVo> doCancelOrder(List<FmsExpenseApplyItem> cancelExpenseApplyItems, BizOrderOperateTypeEnum operateType) {
        log.info("作废的费用报销单明细: {}", cancelExpenseApplyItems);
        Map<Long, List<FmsExpenseApplyItem>> expenseApplyItemsMap = cancelExpenseApplyItems.stream().collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        Set<Long> expenseApplyIds = cancelExpenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).collect(Collectors.toSet());
        List<FmsExpenseApply> expenseApplies = list(new LambdaQueryWrapper<FmsExpenseApply>().in(FmsExpenseApply::getApplyId, expenseApplyIds));
        if (CollUtil.isEmpty(expenseApplies)) {
            return Collections.emptyList();
        }
        log.info("作废的费用报销单: {}", expenseApplies);
        // 待审核的 取消审核
        cancelProcess(expenseApplies);
        Date now = new Date();
        // 1.作废费用报销单明细
        updateApplyItemsIsCancel(cancelExpenseApplyItems, operateType, now);
        // 查询所有的费用报销单的明细
        List<FmsExpenseApplyItem> allExpenseApplyItems = expenseApplyItemService.list(
                new LambdaQueryWrapper<FmsExpenseApplyItem>().in(FmsExpenseApplyItem::getApplyId, expenseApplyIds));
        Map<Long, List<FmsExpenseApplyItem>> allExpenseApplyItemsMap = allExpenseApplyItems.stream()
                .collect(Collectors.groupingBy(FmsExpenseApplyItem::getApplyId));
        // 传入下游付款单的组装数据
        List<FmsPaymentBillCancelAmountVo> paymentBillCancelAmountVos = new ArrayList<>();
        List<Long> updateApplyBillIds = new ArrayList<>();
        // 费用报销单作废
        List<FmsExpenseApply> cancelExpenseBills = new ArrayList<>();
        for (FmsExpenseApply expenseApply : expenseApplies) {
            Long applyId = expenseApply.getApplyId();
            // 作废的关联单据金额
            BigDecimal cancelApplyAmount = expenseApplyItemsMap.get(applyId)
                    .stream().map(FmsExpenseApplyItem::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 所有的关联单据
            List<FmsExpenseApplyItem> relationOrdersList = allExpenseApplyItemsMap.get(applyId);
            boolean normalRelation = relationOrdersList.stream().anyMatch(r -> r.getIsCancel().equals(BizOrderIsCancelEnum.NORMAL.getValue()));
            if (normalRelation) {
                // 部分作废
                paymentBillCancelAmountVos.add(buildPaymentBillCancelAmountVo(applyId, cancelApplyAmount, Boolean.FALSE));
                updateApplyBillIds.add(applyId);
            } else {
                // 整单作废，关联订单是全部作废才整单作废
                boolean isAllCancel = relationOrdersList.stream().allMatch(r -> r.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue()));
                if (Objects.equals(expenseApply.getApplyStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()) ||
                        Objects.equals(expenseApply.getApplyStatus(), BizOrderStatusEnum.EXECUTE.getValue()) ||
                        (Objects.equals(expenseApply.getApplyStatus(), BizOrderStatusEnum.COMPLETED.getValue()) && isAllCancel)) {
                    cancelExpenseBills.add(expenseApply);
                }
                paymentBillCancelAmountVos.add(buildPaymentBillCancelAmountVo(applyId, cancelApplyAmount, Boolean.TRUE));
            }
        }
        // 批量作废单据
        if (CollUtil.isNotEmpty(cancelExpenseBills)) {
            updateExpenseBillApplyStatus(cancelExpenseBills, now, operateType);
        }
        // 如果存在正常状态的关联单据，则更新单据状态为未完成
        if (CollUtil.isNotEmpty(updateApplyBillIds)) {
            update(new LambdaUpdateWrapper<FmsExpenseApply>()
                    .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsExpenseApply::getApplyId, updateApplyBillIds)
                    .eq(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        }
        return paymentBillCancelAmountVos;
    }

    /**
     * 获取费用报销单
     *
     * @param expenseApplyIds 费用报销单id集合
     * @return {@link List }<{@link FmsExpenseApply }>
     */
    public List<FmsExpenseApply> getExpenseApplyList(Set<Long> expenseApplyIds) {
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<FmsExpenseApply>().in(FmsExpenseApply::getApplyId, expenseApplyIds));
    }

    public Set<Long> getExpenseApplyIds(Set<Long> parentOrderIds) {
        List<FmsExpenseApplyItem> relationExpenseApplyItems = getExpenseApplyItems(parentOrderIds);
        if (CollUtil.isEmpty(relationExpenseApplyItems)) {
            return Collections.emptySet();
        }
        return relationExpenseApplyItems.stream().map(FmsExpenseApplyItem::getApplyId).collect(Collectors.toSet());
    }

    public List<FmsExpenseApplyItem> getExpenseApplyItems(Set<Long> parentOrderIds) {
        return expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .in(FmsExpenseApplyItem::getSourceBillId, parentOrderIds));
    }

    /**
     * 费用报销单整单作废
     *
     * @param expenseApplies 作废的费用报销单
     * @param now            当前时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateExpenseBillApplyStatus(List<FmsExpenseApply> expenseApplies, Date now, BizOrderOperateTypeEnum operateType) {
        List<Long> cancelBillIds = expenseApplies.stream().map(FmsExpenseApply::getApplyId).distinct()
                .toList();
        LambdaUpdateWrapper<FmsExpenseApply> expenseApplyWrapper = new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(FmsExpenseApply::getCancelTime, now)
                .in(FmsExpenseApply::getApplyId, cancelBillIds);
        if (operateType.isClose()) {
            expenseApplyWrapper.ne(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(expenseApplyWrapper);
        // 仅清理实际落为已作废的单据；关闭时状态不变的已完成单据保留关联。
        List<Long> cancelledExpenseIds = list(new LambdaQueryWrapper<FmsExpenseApply>()
                .select(FmsExpenseApply::getApplyId)
                .in(FmsExpenseApply::getApplyId, cancelBillIds)
                .eq(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                .stream().map(FmsExpenseApply::getApplyId).toList();
        travelExpenseLinkService.unbindByExpenseIds(cancelledExpenseIds);
    }

    /**
     * 费用报销单部分明细作废
     *
     * @param expenseApplyItems 作废的明细
     * @param now               当前时间
     */
    public void updateApplyItemsIsCancel(List<FmsExpenseApplyItem> expenseApplyItems, BizOrderOperateTypeEnum operateType, Date now) {
        List<Long> cancelRelationIds = expenseApplyItems.stream().map(FmsExpenseApplyItem::getItemId).collect(Collectors.toList());
        expenseApplyItemService.updateIsCancel(cancelRelationIds, BizOrderIsCancelEnum.convert(operateType), now);
    }

    /**
     * 取消流程
     *
     * @param expenseApplies 作废的费用报销单
     */
    public void cancelProcess(List<FmsExpenseApply> expenseApplies) {
        List<Long> pendingIds = expenseApplies.stream()
                .filter(item -> Objects.equals(item.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(FmsExpenseApply::getApplyId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<FmsExpenseApply>()
                    .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(FmsExpenseApply::getApplyId, pendingIds)
            );
        }
    }

    /**
     * 构建付款单作废对象
     *
     * @param paymentApplyBillId 费用报销单id
     * @param cancelApplyAmount  作废金额
     * @return {@link FmsPaymentBillCancelAmountVo }
     */
    public FmsPaymentBillCancelAmountVo buildPaymentBillCancelAmountVo(Long paymentApplyBillId, BigDecimal cancelApplyAmount,
                                                                       Boolean isWholeCancel) {
        FmsPaymentBillCancelAmountVo paymentBillCancelAmountVo = new FmsPaymentBillCancelAmountVo();
        paymentBillCancelAmountVo.setOrderId(paymentApplyBillId);
        paymentBillCancelAmountVo.setIsWholeCancel(isWholeCancel);
        paymentBillCancelAmountVo.setDeductionAmount(cancelApplyAmount);
        return paymentBillCancelAmountVo;
    }

    public void checkIsFreeze(List<FmsExpenseApply> checkFmsExpenseApplies, BizOrderOperateTypeEnum operateTypeEnum) {
        List<FmsExpenseApply> freezingOrders = checkFmsExpenseApplies.stream().filter(FmsExpenseApply::getOrderFreezeStatus)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(freezingOrders)) {
            String freezingOrderCodes = freezingOrders.stream().map(FmsExpenseApply::getApplyCode).collect(Collectors.joining(StrPool.COMMA));
            throw new ServiceException(OrderCancelErrorCode.ORDER_FREEZING_FORBID_CLOSE, freezingOrderCodes, operateTypeEnum.getOperateType());
        }
    }

    public boolean checkRevoke(List<Long> sourceOrderIds) {
        // 获取关联订单信息
        Set<Long> expenseApplyIds = getExpenseApplyIds(Sets.newHashSet(sourceOrderIds));
        if (CollUtil.isEmpty(expenseApplyIds)) {
            return false;
        }
        List<FmsExpenseApply> expenseApplies = getExpenseApplyList(expenseApplyIds);
        return expenseApplies.stream().anyMatch(apply -> apply.getApplyStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()));
    }
}
