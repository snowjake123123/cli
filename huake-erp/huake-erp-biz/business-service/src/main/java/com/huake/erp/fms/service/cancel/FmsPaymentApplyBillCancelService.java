package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.dao.FmsPaymentApplyBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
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

import static java.util.stream.Collectors.toSet;

/**
 * 付款申请单作废服务类
 *
 * @author lw
 * @since 2024-11-13
 */
@Service
@Slf4j
public class FmsPaymentApplyBillCancelService extends ServiceImpl<FmsPaymentApplyBillMapper, FmsPaymentApplyBillBase> {

    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsApplyBillRelationOrderService relationBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsPaymentBillCancelService paymentBillCancelService;

    /**
     * 根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds   上游订单id集合
     * @param excludeCompleted 是否排除已完成
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds, Boolean excludeCompleted) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        log.info("FmsPaymentApplyBillCancelService::getOrderCreatorList: {}", parentOrderIds);
        // 获取关联订单对应的付款申请单
        Set<Long> paymentApplyBillIds = paymentApplyBillService.getBillIdsByRelation(parentOrderIds);
        if (CollUtil.isEmpty(paymentApplyBillIds)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        LambdaQueryWrapper<FmsPaymentApplyBillBase> wrapper = new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds)
                .ne(FmsPaymentApplyBillBase::getCreateBy, CommonConstants.SYSTEM_BY);
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = list(wrapper);
        if (CollUtil.isEmpty(paymentApplyBillBases)) {
            return creatorVos;
        }
        for (FmsPaymentApplyBillBase paymentApplyBillBase : paymentApplyBillBases) {
            if (excludeCompleted && Objects.equals(paymentApplyBillBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                continue;
            }
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(paymentApplyBillBase.getBillId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            bizOrderCreatorVo.setOrderCode(paymentApplyBillBase.getBillCode());
            bizOrderCreatorVo.setCreateBy(paymentApplyBillBase.getCreateBy());
            bizOrderCreatorVo.setCreateName(paymentApplyBillBase.getCreateName());
            creatorVos.add(bizOrderCreatorVo);
        }
        // 关联的付款单的创建人
        List<BizOrderCreatorVO> orderCreatorList = paymentBillCancelService.getOrderCreatorList(paymentApplyBillIds, excludeCompleted);
        if (CollUtil.isNotEmpty(orderCreatorList)) {
            creatorVos.addAll(orderCreatorList);
        }
        return creatorVos;
    }

    /**
     * 冻结关联订单及对应的付款申请单，并处理相关业务
     * 该方法使用了事务注解，确保在发生异常时能够回滚
     *
     * @param parentOrderIds 父订单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        // 参数校验：如果父订单ID集合为空，则直接返回
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("FmsPaymentApplyBillCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        // 获取关联订单对应的付款申请单
        List<FmsApplyBillRelationOrder> billRelationOrders = paymentApplyBillService.getPaymentApplyBillByRelation(Lists.newArrayList(parentOrderIds));
        // 再次校验：如果没有找到关联的付款申请单，则直接返回
        if (CollUtil.isEmpty(billRelationOrders)) {
            return;
        }
        // 获取关联订单对应的付款申请单
        Set<Long> paymentApplyBillIds = billRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(Collectors.toSet());
        // 付款申请单冻结
        update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));
        // 关联的付款单冻结
        Set<Long> relationIds = billRelationOrders.stream().map(FmsApplyBillRelationOrder::getId).collect(Collectors.toSet());
        relationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsApplyBillRelationOrder::getId, relationIds));
        // 关联的付款单解除冻结
        paymentBillCancelService.freezeOrder(paymentApplyBillIds);
    }

    /**
     * 解冻付款申请单及付款单
     *
     * @param parentOrderIds 上游单据id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("FmsPaymentApplyBillCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<FmsApplyBillRelationOrder> billRelationOrders = relationBillService.list(
                new LambdaQueryWrapper<FmsApplyBillRelationOrder>().in(FmsApplyBillRelationOrder::getRelationId, parentOrderIds));
        if (CollUtil.isEmpty(billRelationOrders)) {
            return;
        }
        Set<Long> unFreezePaymentApplyBillIds = doUnFreezeOrder(billRelationOrders);
        // 关联的付款单解除冻结
        paymentBillCancelService.unFreezeOrder(unFreezePaymentApplyBillIds);
    }

    /**
     * 解冻付款申请单
     *
     * @param billRelationOrders 需要解冻的关联订单集合
     */
    public Set<Long> doUnFreezeOrder(List<FmsApplyBillRelationOrder> billRelationOrders) {
        Set<Long> relationIds = billRelationOrders.stream().map(FmsApplyBillRelationOrder::getId).collect(Collectors.toSet());
        // 付款申请单关联订单解冻
        relationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsApplyBillRelationOrder::getId, relationIds));
        Set<Long> paymentApplyBillIds = billRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(Collectors.toSet());
        // 查询冻结中的关联订单
        List<FmsApplyBillRelationOrder> applyBillRelationOrders = relationBillService
                .list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getBillId, paymentApplyBillIds)
                        .eq(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.TRUE));
        // 将冻结中的关联订单从总的集合中移除
        if (CollUtil.isNotEmpty(applyBillRelationOrders)) {
            for (FmsApplyBillRelationOrder applyBillRelationOrder : applyBillRelationOrders) {
                paymentApplyBillIds.remove(applyBillRelationOrder.getBillId());
            }
        }
        // 如果没有需要解冻的订单，则直接返回
        if (CollUtil.isEmpty(paymentApplyBillIds)) {
            return Collections.emptySet();
        }
        // 付款申请单解除冻结
        update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));
        return paymentApplyBillIds;
    }

    /**
     * 撤回付款申请单
     *
     * @param parentOrderIds 采购单据id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void revokeOrder(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        BizOrderOperateTypeEnum revoke = BizOrderOperateTypeEnum.REVOKE;
        log.info("FmsPaymentApplyBillCancelService::revokeOrder: {},operateType：{}", parentOrderIds, revoke);
        // 查询撤回的关联订单集合
        List<FmsApplyBillRelationOrder> revokeRelationOrders = relationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getRelationId, parentOrderIds));
        if (CollUtil.isEmpty(revokeRelationOrders)) {
            return;
        }
        Date now = new Date();
        // 撤回的关联订单对应的付款申请单集合
        Set<Long> paymentApplyBillIds = revokeRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(Collectors.toSet());
        // 1.作废关联订单
        updateApplyRelationIsCancel(revokeRelationOrders, BizOrderOperateTypeEnum.CANCEL, now);
        // 付款申请单下所有的关联订单（不包含此次撤回的、关闭、作废的），如果还有正常的单据，需要拆单
        List<FmsApplyBillRelationOrder> normalRelationOrders = relationBillService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, paymentApplyBillIds)
                .notIn(FmsApplyBillRelationOrder::getRelationId, parentOrderIds)
                .in(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(normalRelationOrders)) {
            // 拆单
            paymentApplyBillService.splitOrder(normalRelationOrders);
        }
        // 批量作废单据
        if (CollUtil.isNotEmpty(paymentApplyBillIds)) {
            updatePaymentApplyBillCancel(Lists.newArrayList(paymentApplyBillIds), now, BizOrderOperateTypeEnum.CANCEL);
            // 待审核的 取消审核
            List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                    .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));
            if (CollUtil.isNotEmpty(paymentApplyBillBases)) {
                cancelProcess(paymentApplyBillBases);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds, BizOrderOperateTypeEnum operateType) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("FmsPaymentApplyBillCancelService::cancelOrder: {},operateType：{}", parentOrderIds, operateType);
        List<FmsApplyBillRelationOrder> cancelBillRelationOrders = paymentApplyBillService.getPaymentApplyBillByRelation(Lists.newArrayList(parentOrderIds));
        if (CollUtil.isEmpty(cancelBillRelationOrders)) {
            return;
        }

        List<FmsPaymentBillCancelAmountVo> paymentBillCancelAmountVos = doCancelOrder(cancelBillRelationOrders, operateType);
        // 付款单作废
        if (CollUtil.isNotEmpty(paymentBillCancelAmountVos)) {
            paymentBillCancelService.cancelOrder(paymentBillCancelAmountVos, operateType, parentOrderIds);
        }
    }

    /**
     * 执行作废付款申请单
     *
     * @param cancelBillRelationOrders 作废的关联订单
     * @param operateType              操作类型
     * @return {@link List }<{@link FmsPaymentBillCancelAmountVo }>
     */
    public List<FmsPaymentBillCancelAmountVo> doCancelOrder(List<FmsApplyBillRelationOrder> cancelBillRelationOrders, BizOrderOperateTypeEnum operateType) {
        Set<Long> paymentApplyBillIds = cancelBillRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId).collect(Collectors.toSet());
        Map<Long, List<FmsApplyBillRelationOrder>> relationBillMap = cancelBillRelationOrders.stream().collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getBillId));
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));
        if (CollUtil.isEmpty(paymentApplyBillBases)) {
            return Collections.emptyList();
        }
        log.info("作废的付款申请单集合: {}", paymentApplyBillBases);
        // 待审核的 取消审核
        cancelProcess(paymentApplyBillBases);
        Date now = new Date();
        // 1.作废关联订单
        updateApplyRelationIsCancel(cancelBillRelationOrders, operateType, now);
        // 2.作废付款申请单
        // 查询付款申请单所有关联单据
        List<FmsApplyBillRelationOrder> applyBillRelationOrders = relationBillService
                .list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getBillId, paymentApplyBillIds));
        Map<Long, List<FmsApplyBillRelationOrder>> applyBillRelationOrdersMap = applyBillRelationOrders.stream()
                .collect(Collectors.groupingBy(FmsApplyBillRelationOrder::getBillId));
        // 作废付款申请单
        List<FmsPaymentApplyBillBase> cancelPaymentApplyBillBases = new ArrayList<>();
        List<Long> updatePaymentApplyBillIds = new ArrayList<>();
        // 传入下游付款单的组装数据
        List<FmsPaymentBillCancelAmountVo> paymentBillCancelAmountVos = new ArrayList<>();
        for (FmsPaymentApplyBillBase paymentApplyBillBase : paymentApplyBillBases) {
            Long paymentApplyBillId = paymentApplyBillBase.getBillId();
            // 作废的关联单据金额
            BigDecimal cancelApplyAmount = relationBillMap.get(paymentApplyBillId)
                    .stream().map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 所有的关联单据
            List<FmsApplyBillRelationOrder> relationOrdersList = applyBillRelationOrdersMap.get(paymentApplyBillId);
            boolean normalRelation = relationOrdersList.stream().anyMatch(r -> r.getIsCancel().equals(BizOrderIsCancelEnum.NORMAL.getValue()));
            if (normalRelation) {
                // 部分作废
                paymentBillCancelAmountVos.add(buildPaymentBillCancelAmountVo(paymentApplyBillId, cancelApplyAmount, Boolean.FALSE));
                updatePaymentApplyBillIds.add(paymentApplyBillId);
            } else {
                // 整单作废，已完成的单据中关联订单是全部作废才整单作废
                boolean isAllCancel = relationOrdersList.stream().allMatch(r -> r.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue()));
                if (Objects.equals(paymentApplyBillBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()) ||
                        Objects.equals(paymentApplyBillBase.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue()) ||
                        (Objects.equals(paymentApplyBillBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()) && isAllCancel)) {
                    cancelPaymentApplyBillBases.add(paymentApplyBillBase);
                }
                paymentBillCancelAmountVos.add(buildPaymentBillCancelAmountVo(paymentApplyBillId, cancelApplyAmount, Boolean.TRUE));
            }
        }
        // 批量作废单据
        if (CollUtil.isNotEmpty(cancelPaymentApplyBillBases)) {
            List<Long> cancelBillIds = cancelPaymentApplyBillBases.stream().map(FmsPaymentApplyBillBase::getBillId)
                    .distinct().toList();
            updatePaymentApplyBillCancel(cancelBillIds, now, operateType);
        }
        // 如果存在正常状态的关联单据，则更新单据状态为未完成
        if (CollUtil.isNotEmpty(updatePaymentApplyBillIds)) {
            update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsPaymentApplyBillBase::getBillId, updatePaymentApplyBillIds)
                    .eq(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        }
        return paymentBillCancelAmountVos;
    }

    /**
     * 费用报销单整单作废
     *
     * @param cancelBillIds 作废的费用报销单
     * @param now           当前时间
     * @param operateType   操作类型
     */
    public void updatePaymentApplyBillCancel(List<Long> cancelBillIds, Date now, BizOrderOperateTypeEnum operateType) {
        LambdaUpdateWrapper<FmsPaymentApplyBillBase> paymentApplyWrapper = new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(FmsPaymentApplyBillBase::getCancelTime, now)
                .in(FmsPaymentApplyBillBase::getBillId, cancelBillIds);
        if (operateType.isClose()) {
            paymentApplyWrapper.ne(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(paymentApplyWrapper);
    }

    public void cancelProcess(List<FmsPaymentApplyBillBase> paymentApplyBillBases) {
        List<Long> pendingIds = paymentApplyBillBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(FmsPaymentApplyBillBase::getBillId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(FmsPaymentApplyBillBase::getBillId, pendingIds)
            );
        }
    }

    /**
     * 构建付款单作废对象
     *
     * @param paymentApplyBillId 付款申请单id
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

    /**
     * 校验单据是否可作废/关闭
     *
     * @param sourceOrderIds  上游单据id集合
     * @param sourceOrderType 上游单据类型
     * @param operateTypeEnum 操作类型
     */
    public void checkOrderCancel(Set<Long> sourceOrderIds, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum) {
        // 付款申请单
        List<FmsApplyBillRelationOrder> fmsPaymentRelationBills = relationBillService.list(
                new LambdaQueryWrapper<FmsApplyBillRelationOrder>().in(FmsApplyBillRelationOrder::getRelationId, sourceOrderIds));
        if (CollUtil.isEmpty(fmsPaymentRelationBills)) {
            return;
        }
        Set<Long> applyBillIds = fmsPaymentRelationBills.stream().map(FmsApplyBillRelationOrder::getBillId).collect(toSet());
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.list(
                new LambdaQueryWrapper<FmsPaymentApplyBillBase>().in(FmsPaymentApplyBillBase::getBillId, applyBillIds));
        checkIsFreeze(paymentApplyBillBases, operateTypeEnum);
        // 校验付款单
        paymentBillCancelService.checkOrderCancel(applyBillIds, operateTypeEnum);
    }

    public void checkIsFreeze(List<FmsPaymentApplyBillBase> checkPaymentApplyBillBases, BizOrderOperateTypeEnum operateTypeEnum) {
        List<FmsPaymentApplyBillBase> freezingOrders = checkPaymentApplyBillBases.stream().filter(FmsPaymentApplyBillBase::getOrderFreezeStatus)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(freezingOrders)) {
            String freezingOrderCodes = freezingOrders.stream().map(FmsPaymentApplyBillBase::getBillCode).collect(Collectors.joining(StrPool.COMMA));
            throw new ServiceException(OrderCancelErrorCode.ORDER_FREEZING_FORBID_CLOSE, freezingOrderCodes, operateTypeEnum.getOperateType());
        }
    }

    /**
     * 判断是否存在已完成的付款申请单
     *
     * @param sourceOrderIds 源单集合
     * @return boolean true 存在已完成付款申请单 false 不存在已完成的付款申请单
     */
    public boolean checkCompletedRevoke(List<Long> sourceOrderIds) {
        // 获取关联订单信息
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.getPaymentApplyBillByRelationIds(sourceOrderIds,
                Lists.newArrayList(BizOrderStatusEnum.COMPLETED.getValue()));
        return CollUtil.isNotEmpty(paymentApplyBillBases);
    }


    /**
     * 判断是否存在已完成的付款申请单
     *
     * @param sourceOrderIds 源单集合
     * @return boolean true 存在已完成付款申请单 false 不存在已完成的付款申请单
     */
    public boolean checkRevoke(List<Long> sourceOrderIds) {
        // 获取关联订单信息
        List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.getPaymentApplyBillByRelationIds(sourceOrderIds,
                Lists.newArrayList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()));
        return CollUtil.isNotEmpty(paymentApplyBillBases);
    }

    public void updateApplyRelationIsCancel(List<FmsApplyBillRelationOrder> cancelBillRelationOrders, BizOrderOperateTypeEnum operateType, Date now) {
        List<Long> cancelIds = cancelBillRelationOrders.stream().map(FmsApplyBillRelationOrder::getId).collect(Collectors.toList());
        if (operateType.equals(BizOrderOperateTypeEnum.CANCEL) || operateType.equals(BizOrderOperateTypeEnum.CLOSED)) {
            relationBillService.updateIsCancel(cancelIds, BizOrderIsCancelEnum.convert(operateType), now);
        }
    }
}
