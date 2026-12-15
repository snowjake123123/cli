package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsPaymentCancelBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillMergeRelation;
import com.huake.erp.fms.entity.FmsPaymentCancelBill;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsRefundStatusEnum;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.WmsSettlementCallbackService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 付款单审核触发业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-01
 */
@Slf4j
@Service("fmsPaymentBillApproveService")
public class FmsPaymentBillApproveService {

    /**
     * 付款单服务
     */
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    /**
     * 付款单关联订单服务
     */
    @Resource
    private FmsPaymentRelationBillService relationBillService;
    /**
     * 付款申请单服务
     */
    @Resource
    private FmsPaymentApplyBillService applyBillService;
    /**
     * 付款申请单关联订单服务
     */
    @Resource
    private FmsApplyBillRelationOrderService applyRelationBillService;
    /**
     * 采购订单服务
     */
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    /**
     * 费用报销申请服务
     */
    @Resource
    private FmsExpenseApplyService expenseApplyService;
    /**
     * 进项发票服务
     */
    @Resource
    private FmsInputInvoiceService inputInvoiceService;
    /**
     * 退款申请单服务
     */
    @Resource
    private FmsRefundApplyBillService refundApplyBillService;

    @Resource
    private WmsSettlementCallbackService wmsSettlementCallbackService;

    /**
     * 合并付款单据关联信息服务
     */
    @Resource
    private FmsPaymentBillMergeRelationService mergeRelationService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private FmsPaymentCancelBillMapper paymentCancelBillMapper;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;

    /**
     * 付款单审核通过触发业务
     *
     * @param formId 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvePass(Long formId) {
        FmsPaymentBillBase paymentBillBase = paymentBillBaseService.getById(formId);
        // 修改单据状态
        paymentBillBase.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        paymentBillBase.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        paymentBillBase.setSubmitDate(new Date());
        // 计算扣减金额
        calculateAmount(paymentBillBase);
        paymentBillBaseService.updateById(paymentBillBase);
        //修改子单
        List<FmsPaymentBillMergeRelation> mergeRelations = mergeRelationService.list(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                .eq(FmsPaymentBillMergeRelation::getMergeBillId, formId));
        if (CollUtil.isNotEmpty(mergeRelations)) {
            List<Long> subIds = mergeRelations.stream().map(FmsPaymentBillMergeRelation::getSourceBillId).toList();
            paymentBillBaseService.update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                    .set(FmsPaymentBillBase::getUpdateTime, paymentBillBase.getUpdateTime())
                    .set(FmsPaymentBillBase::getUpdateBy, paymentBillBase.getUpdateBy())
                    .in(FmsPaymentBillBase::getBillId, subIds));
        }
        // 付款单获取关联上游单据的id集合
        List<FmsPaymentRelationBill> fmsPaymentRelationBills = relationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                        .eq(FmsPaymentRelationBill::getBillId, formId));
        List<Long> paymentRelationBillIds = fmsPaymentRelationBills.stream()
                .map(FmsPaymentRelationBill::getRelationId).toList();
        // 付款申请单
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType())) {
            editPaymentApplyBillPaymentStatus(paymentRelationBillIds);
        }
        // 费用报销单 or 差旅报销单
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(paymentBillBase.getSourceBillType())
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue()
                .equals(paymentBillBase.getSourceBillType())) {
            // 修改费用报销单付款状态
            expenseApplyService.update(new LambdaUpdateWrapper<FmsExpenseApply>()
                    .set(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.PAID.getVal())
                    .in(FmsExpenseApply::getApplyId, paymentRelationBillIds));
        }
        // 退款申请单
        if (BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType())) {
            refundApplyBillService.update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                    .set(FmsRefundApplyBillBase::getRefundStatus, FmsRefundStatusEnum.REFUNDED.getVal())
                    .in(FmsRefundApplyBillBase::getBillId, paymentRelationBillIds));
            List<FmsRefundApplyBillBase> refundApplyBills = refundApplyBillService.list(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                    .in(FmsRefundApplyBillBase::getBillId, paymentRelationBillIds));
            if (CollUtil.isNotEmpty(refundApplyBills)) {
                List<Long> afterSalesOrderIds = refundApplyBills.stream()
                        .filter(refund -> refund.getSourceOrderType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()))
                        .map(FmsRefundApplyBillBase::getSourceOrderId).toList();
                // 修改售后服务单退款状态
                for (Long afterSalesOrderId : afterSalesOrderIds) {
                    afterSalesOrderService.updateAfterOrderRelationStatus(null, afterSalesOrderId, null,
                            null, BizAfterSaleOrderOtherStatusEnum.ALL.getCode());
                }
            }
        }
        // 生成进项发票(借款单及销售退货单生成的付款单，不生成进项票)
//        if (ObjectUtil.notEqual(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue(), paymentBillBase.getSourceBillType())
//                && ObjectUtil.notEqual(BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue(), paymentBillBase.getSourceBillType())) {
//            inputInvoiceService.generateInputInvoice(formId);
//        }

        // 发送消息给关联单据 源制单人
        if (CollUtil.isNotEmpty(paymentRelationBillIds) &&
                (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(paymentBillBase.getSourceBillType())
                        || BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType())
                        || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(paymentBillBase.getSourceBillType())
                        || BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue().equals(paymentBillBase.getSourceBillType())
                        || BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType()))) {
            for (FmsPaymentRelationBill relationBill : fmsPaymentRelationBills) {
                MessagePushParam messagePushParam = new MessagePushParam();
                MessageBodyParam messageBodyParam = new MessageBodyParam();
                messagePushParam.setToIds(Collections.singleton(relationBill.getRelationBy()));
                // 消息体占位符
                Object[] contentParams = {
                        CommonI18nParamUtil.getCurlyBracesParam(paymentBillBase.getSourceBillType()),
                        relationBill.getRelationCode()};
                List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                messageJumpParamVos.add(new MessageJumpParamVo(relationBill.getRelationId(), BizSourceBillTypeEnum.getByValue(paymentBillBase.getSourceBillType()).getValue(),
                        relationBill.getRelationCode(), relationBill.getRelationBy()));
                messageBodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(messageBodyParam);
                messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
                MessagePushUtil.syncPushMessage(MessageKeyEnum.PAYMENT_BILL_SUBMIT_RELATION_CREATOR_MSG, messagePushParam);
            }
        }

        return PcsBizEventResult.success();
    }

    /**
     * 付款单审核驳回触发业务
     *
     * @param formId 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        paymentBillBaseService.update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(FmsPaymentBillBase::getBillId, formId));
        return PcsBizEventResult.success();
    }

    /**
     * 修改付款申请单及上游单据付款状态
     *
     * @param paymentApplyBillIds 付款申请单ids
     */
    private void editPaymentApplyBillPaymentStatus(List<Long> paymentApplyBillIds) {
        // 修改付款申请单付款状态
        applyBillService.update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.PAID.getVal())
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));

        // 获取付款申请单的关联订单信息
        List<FmsApplyBillRelationOrder> relationBillsByApplyId = applyRelationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getBillId, paymentApplyBillIds));

        List<Integer> relationBillTypes = relationBillsByApplyId.stream().map(FmsApplyBillRelationOrder::getRelationBillType)
                .filter(Objects::nonNull).distinct().toList();
        if (relationBillTypes.size() != 1) {
            log.error("付款申请单关联订单有多个不同原单类型，数据存在异常，请联系管理员, {}", relationBillsByApplyId);
            throw new ServiceException(FmsErrorCode.E70874);
        }

        // 获取所有关联订单id
        List<Long> relationIds = relationBillsByApplyId.stream()
                .map(FmsApplyBillRelationOrder::getRelationId).distinct().toList();

        // 修改付款申请单关联订单付款状态
        List<Long> partialPayment = new ArrayList<>();
        List<Long> accountPaid = new ArrayList<>();

        // 根据关联订单ids查询关联订单已付款的申请总金额
        List<FmsApplyBillRelationOrder> totalApplyAmountByRelationIds = new ArrayList<>();
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relationBillTypes.get(0))) {
            totalApplyAmountByRelationIds = applyRelationBillService.getBaseMapper()
                    .listTotalApplyAmountByRelationIds(relationIds, BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            totalApplyAmountByRelationIds.forEach(e -> {
                if (Objects.isNull(e.getRelationAmount())) {
                    return;
                }
                // 如果申请金额 = 订单金额，就是已付款，否则为部分付款
                if (e.getRelationAmount().compareTo(e.getApplyAmount()) == NumberConstants.INTEGER_ZERO) {
                    accountPaid.add(e.getRelationId());
                }
                if (e.getRelationAmount().compareTo(e.getApplyAmount()) > NumberConstants.INTEGER_ZERO) {
                    partialPayment.add(e.getRelationId());
                }
            });

        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationBillTypes.get(0))) {
            totalApplyAmountByRelationIds = applyRelationBillService.getBaseMapper()
                    .listTotalApplyAmountByRelationIds(relationIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            // 采购变更后申请单金额快照可能已过期，零金额判断必须批量读取当前采购订单。
            Set<Long> zeroAmountPurchaseIds = purchaseOrderService.listByIds(relationIds).stream()
                    .filter(i -> i.getTotalOrderAmount() != null && i.getTotalOrderAmount().compareTo(BigDecimal.ZERO) == 0)
                    .map(BizPurchaseOrderBase::getOrderId).collect(Collectors.toSet());
            accountPaid.addAll(zeroAmountPurchaseIds);
            totalApplyAmountByRelationIds.forEach(e -> {
                if (zeroAmountPurchaseIds.contains(e.getRelationId())) {
                    return;
                }
                if (Objects.isNull(e.getBaseCurrencyAmount())) {
                    return;
                }
                // 如 果申请金额= 订单本位币金额，就是已付款，否则为部分付款
                if (e.getBaseCurrencyAmount().compareTo(e.getApplyAmount()) == NumberConstants.INTEGER_ZERO) {
                    accountPaid.add(e.getRelationId());
                }
                if (e.getBaseCurrencyAmount().compareTo(e.getApplyAmount()) > NumberConstants.INTEGER_ZERO) {
                    partialPayment.add(e.getRelationId());
                }
            });
        }

        // 判断关联订单类型
        FmsPaymentApplyBillBase applyBillBase = applyBillService.getById(paymentApplyBillIds.get(0));
        // TODO 选单暂时更改获取源单类型方式：从关联订单获取，目前关联订单只能同一种类型，后续变更
        Integer sourceBillType = applyRelationBillService.getSourceBillTypeByApplyBillId(applyBillBase.getBillId());
        // 采购订单
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceBillType)) {
            editPurchaseOrderPaymentStatus(partialPayment, accountPaid, applyBillBase);
        }
        // 物流结算单
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(sourceBillType)) {
            wmsSettlementCallbackService.updatePaymentStatus(
                    CollUtil.unionAll(partialPayment, accountPaid), FmsPaymentStatusEnum.PAID.getVal());
        }

    }

    /**
     * 修改采购订单付款状态
     *
     * @param partialPayment 部分付款单据id
     * @param accountPaid    付款已满足的采购订单ID，包含无需付款订单
     * @param applyBillBase  本次付款关联的付款申请单
     */
    private void editPurchaseOrderPaymentStatus(List<Long> partialPayment, List<Long> accountPaid, FmsPaymentApplyBillBase applyBillBase) {
        if (CollUtil.isNotEmpty(partialPayment)) {
            // 修改部分付款
            purchaseOrderService.updatePurchasePaymentStatus(partialPayment, FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal());
            // 获取所有的采购订单信息
            List<BizPurchaseOrderBase> orderBases = purchaseOrderService.listByIds(partialPayment);
            if (CollUtil.isNotEmpty(orderBases)) {
                for (BizPurchaseOrderBase orderBase : orderBases) {
                    // 发送消息
                    MessagePushParam messagePushParam = new MessagePushParam();
                    messagePushParam.setToIds(CollUtil.newArrayList(applyBillBase.getCreateBy()));
                    messagePushParam.setBodyParam(new MessageBodyParam(new Object[]{orderBase.getOrderCode(),
                            CommonI18nParamUtil.getCurlyBracesParam(FmsPaymentStatusEnum.PARTIAL_PAYMENT.getI18nKey())}));

                    List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                    messageJumpParamVos.add(new MessageJumpParamVo(orderBase.getOrderId(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), orderBase.getOrderCode(),
                            orderBase.getCreateBy()));
                    messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
                    MessagePushUtil.syncPushMessage(MessageKeyEnum.PAYMENT_NOTICE_FOR_PURCHASE_ORDER_MSG, messagePushParam);
                }
            }
        }
        if (CollUtil.isNotEmpty(accountPaid)) {
            // 获取已完成付款的所有采购订单信息
            List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService.listByIds(accountPaid);
            // 拿到已完成付款的所有采购订单的主单id，如果有的话
            Set<Long> completedMasterIds =
                    purchaseOrderBases.stream().map(BizPurchaseOrderBase::getMasterOrderId).collect(Collectors.toSet());
            // 根据主单id获取主单下所有子单信息
            List<BizPurchaseOrderBase> allSubOrderBase = purchaseOrderService
                    .list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                            .in(BizPurchaseOrderBase::getMasterOrderId, completedMasterIds));
            // 获取所有已入库的单据id
            List<Long> entryOrderIds = purchaseOrderBases.stream()
                    .filter(i -> WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(i.getEntryStatus()))
                    .map(BizPurchaseOrderBase::getOrderId).toList();
            // 更新上游单据状态为已完成
            updateUpstreamDocStatusForCompleted(accountPaid, allSubOrderBase, entryOrderIds);
            // 修改已付款
            purchaseOrderService.updatePurchasePaymentStatus(accountPaid, FmsPaymentStatusEnum.PAID.getVal());

            for (BizPurchaseOrderBase orderBase : purchaseOrderBases) {
                // 发送消息
                MessagePushParam messagePushParam = new MessagePushParam();
                messagePushParam.setToIds(CollUtil.newArrayList(applyBillBase.getCreateBy()));
                FmsPaymentStatusEnum paymentStatus = orderBase.getTotalOrderAmount() != null
                        && orderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) == 0
                        ? FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED : FmsPaymentStatusEnum.PAID;
                messagePushParam.setBodyParam(new MessageBodyParam(new Object[]{orderBase.getOrderCode(),
                        CommonI18nParamUtil.getCurlyBracesParam(paymentStatus.getI18nKey())}));

                List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                messageJumpParamVos.add(new MessageJumpParamVo(orderBase.getOrderId(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), orderBase.getOrderCode(),
                        orderBase.getCreateBy()));
                messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
                MessagePushUtil.syncPushMessage(MessageKeyEnum.PAYMENT_NOTICE_FOR_PURCHASE_ORDER_MSG, messagePushParam);
            }
        }
    }

    /**
     * 按全部入库及付款已满足条件汇总采购子单，收票状态不参与完成判断。
     *
     * @param accountPaid           本次付款已满足的采购订单ID
     * @param k                     母单ID
     * @param v                     母单下全部子单
     * @param editCompletedOrderIds 待完成的采购订单ID
     */
    private static void getCompletedOrderIds(List<Long> accountPaid,
                                             Long k,
                                             List<BizPurchaseOrderBase> v,
                                             List<Long> editCompletedOrderIds) {
        int completedCount = NumberConstants.ZERO;
        for (BizPurchaseOrderBase i : v) {
            // 已完成子单参与汇总；仅执行中子单需要回写，关闭、作废状态不参与完成。
            if (!Objects.equals(i.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                    && !Objects.equals(i.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                continue;
            }
            if (!WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(i.getEntryStatus())) {
                continue;
            }
            // 本次付款、已有付款和无需付款均满足付款条件，同一子单只累计一次。
            if (accountPaid.contains(i.getOrderId())
                    || FmsPaymentStatusEnum.PAID.getVal().equals(i.getPaymentStatus())
                    || FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal().equals(i.getPaymentStatus())) {
                if (Objects.equals(i.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
                    editCompletedOrderIds.add(i.getOrderId());
                }
                completedCount++;
            }
        }
        if (v.size() == completedCount) {
            editCompletedOrderIds.add(k);
        }
    }

    private void updateUpstreamDocStatusForCompleted(List<Long> accountPaid,
                                                     List<BizPurchaseOrderBase> allSubOrderBase,
                                                     List<Long> entryOrderIds) {
        if (CollUtil.isNotEmpty(allSubOrderBase)) {
            // 将所有子单根据主单id分组
            Map<Long, List<BizPurchaseOrderBase>> subOrderBaseMap = allSubOrderBase.stream()
                    .collect(Collectors.groupingBy(BizPurchaseOrderBase::getMasterOrderId));

            // 获取需要更新的主单id
            List<Long> editCompletedOrderIds = new LinkedList<>();
            subOrderBaseMap.forEach((k, v) -> getCompletedOrderIds(accountPaid, k, v, editCompletedOrderIds));
            // 修改订单状态为已完成
            if (CollUtil.isNotEmpty(editCompletedOrderIds)) {
                purchaseOrderService.completePurchaseOrder(editCompletedOrderIds);
            }
        } else {
            if (CollUtil.isNotEmpty(entryOrderIds)) {
                purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                        .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                        .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                        .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        // 只有执行中单据需要更新单据状态为已完成，已关闭、已作废已完成不需要更新
                        .eq(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                        .in(BizPurchaseOrderBase::getOrderId, entryOrderIds));
            }
        }
    }

    /**
     * 计算作废/关闭需要的扣减金额
     *
     * @param paymentBillBase 付款单据
     */
    public void calculateAmount(FmsPaymentBillBase paymentBillBase) {
        // 查询所有需要扣减的单据
        FmsBillCheckCancelVo checkCancelVo = paymentBillBaseService.getCancelledParentBills(paymentBillBase);
        if (Objects.isNull(checkCancelVo)) {
            return;
        }
        List<FmsApplyBillRelationOrder> deductionPayApplyRelationInfos = checkCancelVo.getDeductionPayApplyRelationInfos();
        List<FmsExpenseApplyItem> deductionExpenseItemInfos = checkCancelVo.getDeductionExpenseItemInfos();
        List<FmsPaymentBillCancelAmountVo> deductionRelationBills = CollUtil.unionAll(checkCancelVo.getCancelRelationBills(), checkCancelVo.getCloseRelationBills());
        BigDecimal deductionAmount = deductionRelationBills.stream().map(FmsPaymentBillCancelAmountVo::getDeductionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 查询不扣减的单据
        List<FmsPaymentCancelBill> unDeductionVo = paymentCancelBillMapper.selectList(
                new LambdaQueryWrapper<FmsPaymentCancelBill>()
                        .in(FmsPaymentCancelBill::getBillId, paymentBillBase.getBillId()));
        if (CollUtil.isNotEmpty(unDeductionVo)) {
            Set<Long> unDeductionBillIds = unDeductionVo.stream().map(FmsPaymentCancelBill::getOrderId).collect(Collectors.toSet());
            deductionAmount = deductionRelationBills.stream().filter(i -> !unDeductionBillIds.contains(i.getOrderId()))
                    .map(FmsPaymentBillCancelAmountVo::getDeductionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            deductionPayApplyRelationInfos = deductionPayApplyRelationInfos.stream().filter(i -> !unDeductionBillIds.contains(i.getRelationId())).collect(Collectors.toList());
            deductionExpenseItemInfos = deductionExpenseItemInfos.stream().filter(i -> !unDeductionBillIds.contains(i.getSourceBillId())).collect(Collectors.toList());
        }
        paymentBillBase.setActuallyAmount(paymentBillBase.getActuallyAmount().subtract(deductionAmount));
        paymentBillBase.setPayableAmount(paymentBillBase.getPayableAmount().subtract(deductionAmount));
        FmsPaymentBillBaseService.setBaseCurrency(paymentBillBase);
        // 更新付款申请单的实际付款状态为已扣除
        if (CollUtil.isNotEmpty(deductionPayApplyRelationInfos)) {
            applyRelationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 2)
                    .in(FmsApplyBillRelationOrder::getId, deductionPayApplyRelationInfos.stream().map(FmsApplyBillRelationOrder::getId).toList()));
        }
        if (CollUtil.isNotEmpty(deductionExpenseItemInfos)) {
            expenseApplyItemService.update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                    .set(FmsExpenseApplyItem::getActualPaymentStatus, 2)
                    .in(FmsExpenseApplyItem::getItemId, deductionExpenseItemInfos.stream().map(FmsExpenseApplyItem::getItemId).toList()));
        }
    }
}
