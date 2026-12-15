package com.huake.erp.fms.service.cancel;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.dao.FmsPaymentBillBaseMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.fms.service.FmsPaymentRelationBillService;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillMergeVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toSet;

/**
 * 付款单作废服务类
 *
 * @author lw
 * @since 2024-11-13
 */
@Service
@Slf4j
public class FmsPaymentBillCancelService extends ServiceImpl<FmsPaymentBillBaseMapper, FmsPaymentBillBase> {

    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    @Resource
    private FmsPaymentRelationBillService relationBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;

    private static final List<Integer> SOURCE_BILL_TYPE = Lists.newArrayList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
            BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());

    private static final List<Integer> SALE_BILL_TYPE = Lists.newArrayList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
            BizSourceBillTypeEnum.EXPORT_ORDER.getValue());

    /**
     * 根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds, Boolean excludeCompleted) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }
        log.info("FmsPaymentBillCancelService::getOrderCreatorList: {}", parentOrderIds);
        // 获取关联订单信息
        List<Long> paymentBillIds = getPaymentBillIdByRelation(parentOrderIds, excludeCompleted);
        if (CollUtil.isEmpty(paymentBillIds)) {
            return CollUtil.newArrayList();
        }
        // 获取付款单信息
        LambdaQueryWrapper<FmsPaymentBillBase> wrapper = new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getBillId, paymentBillIds)
                .ne(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .ne(FmsPaymentBillBase::getCreateBy, CommonConstants.SYSTEM_BY);
        List<FmsPaymentBillBase> paymentBillBases = paymentBillBaseService.list(wrapper);
        List<BizOrderCreatorVO> creatorVos = new ArrayList<>();
        if (CollUtil.isEmpty(paymentBillBases)) {
            return creatorVos;
        }
        for (FmsPaymentBillBase paymentBillBase : paymentBillBases) {
            if (excludeCompleted && Objects.equals(paymentBillBase.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                    && Objects.equals(paymentBillBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                continue;
            }
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(paymentBillBase.getBillId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
            bizOrderCreatorVo.setOrderCode(paymentBillBase.getBillCode());
            bizOrderCreatorVo.setCreateBy(paymentBillBase.getCreateBy());
            bizOrderCreatorVo.setCreateName(paymentBillBase.getCreateName());
            creatorVos.add(bizOrderCreatorVo);
        }
        return creatorVos;
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("FmsPaymentBillCancelService::freezeOrder: {}", parentOrderIds);
        // 获取关联订单信息
        List<FmsPaymentRelationBill> relationBills = getPaymentRelationBillsByParentId(parentOrderIds, Boolean.FALSE);
        if (CollUtil.isEmpty(relationBills)) {
            return;
        }
        // 获取关联订单对应的付款申请单
        Set<Long> paymentBillIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).collect(Collectors.toSet());
        // 付款单冻结
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsPaymentBillBase::getBillId, paymentBillIds));
        // 付款单关联订单冻结
        Set<Long> relationIds = relationBills.stream().map(FmsPaymentRelationBill::getId).collect(Collectors.toSet());
        relationBillService.update(new LambdaUpdateWrapper<FmsPaymentRelationBill>()
                .set(FmsPaymentRelationBill::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsPaymentRelationBill::getId, relationIds));
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("FmsPaymentBillCancelService::unFreezeOrder: {}", parentOrderIds);
        // 获取关联订单信息
        List<FmsPaymentRelationBill> paymentRelationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .in(FmsPaymentRelationBill::getRelationId, parentOrderIds));
        if (CollUtil.isEmpty(paymentRelationBills)) {
            return;
        }
        doUnFreezeOrder(paymentRelationBills);
    }

    public void doUnFreezeOrder(List<FmsPaymentRelationBill> paymentRelationBills) {
        Set<Long> relationIds = paymentRelationBills.stream().map(FmsPaymentRelationBill::getId).collect(toSet());
        // 付款单关联订单解除冻结
        relationBillService.update(new LambdaUpdateWrapper<FmsPaymentRelationBill>()
                .set(FmsPaymentRelationBill::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsPaymentRelationBill::getId, relationIds));
        Set<Long> paymentBillIds = paymentRelationBills.stream().map(FmsPaymentRelationBill::getBillId).collect(toSet());
        // 查询是否存在已冻结的其他关联订单
        List<FmsPaymentRelationBill> relationBills = relationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                        .in(FmsPaymentRelationBill::getBillId, paymentBillIds)
                        .eq(FmsPaymentRelationBill::getOrderFreezeStatus, Boolean.TRUE));
        // 将冻结中的关联订单从总的集合中移除
        if (CollUtil.isNotEmpty(relationBills)) {
            for (FmsPaymentRelationBill relationBill : relationBills) {
                paymentBillIds.remove(relationBill.getBillId());
            }
        }
        // 如果没有需要解冻的订单，则直接返回
        if (CollUtil.isEmpty(paymentBillIds)) {
            return;
        }
        // 付款单解除冻结
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsPaymentBillBase::getBillId, paymentBillIds));
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(List<FmsPaymentBillCancelAmountVo> cancelAmountVos, BizOrderOperateTypeEnum operateType, Set<Long> purchaseIds) {
        log.info("FmsPaymentBillCancelService::cancelOrder: {}", cancelAmountVos);
        if (CollUtil.isEmpty(cancelAmountVos)) {
            return;
        }
        // 查询所有关联的付款单
        Set<Long> parentOrderIds = cancelAmountVos.stream().map(FmsPaymentBillCancelAmountVo::getOrderId).collect(toSet());
        Map<Long, FmsPaymentBillCancelAmountVo> cancelAmontVoMap = cancelAmountVos.stream()
                .collect(Collectors.toMap(FmsPaymentBillCancelAmountVo::getOrderId, Function.identity()));
        List<FmsPaymentRelationBill> paymentRelationBills = getPaymentRelationBillsByParentId(parentOrderIds, Boolean.FALSE);
        if (CollUtil.isEmpty(paymentRelationBills)) {
            return;
        }
        // 筛选出上游整单作废的
        Map<Boolean, List<FmsPaymentRelationBill>> isWholeCancelCancelRelationBillMap = getIsWholeCancelCancelRelationBillMap(paymentRelationBills, cancelAmontVoMap);
        // 上游整单作废
        List<FmsPaymentRelationBill> wholeCancelRelationBills = isWholeCancelCancelRelationBillMap.get(Boolean.TRUE);
        Set<Long> wholeCancelCancelBillIds = wholeCancelRelationBills.stream().map(FmsPaymentRelationBill::getBillId).collect(toSet());
        // 上游部分作废
        List<FmsPaymentRelationBill> partCancelCancelBills = isWholeCancelCancelRelationBillMap.get(Boolean.FALSE);
        Set<Long> partCancelBillIds = partCancelCancelBills.stream().map(FmsPaymentRelationBill::getBillId).collect(toSet());
        // 付款单
        Set<Long> paymentBillIds = paymentRelationBills.stream().map(FmsPaymentRelationBill::getBillId).collect(toSet());
        List<FmsPaymentBillBase> paymentBillBases = getPaymentBillsByBillId(paymentBillIds, operateType);
        if (CollUtil.isEmpty(paymentBillBases)) {
            return;
        }
        // 所有的合并单据
        List<Integer> excludeBillStatusList = operateType.isClose() ? Lists.newArrayList(BizOrderStatusEnum.COMPLETED.getValue()) : null;
        List<FmsPaymentBillMergeVo> mergePaymentBillIdByRelation = paymentBillBaseService
                .getMergePaymentBillIdByRelation(Lists.newArrayList(paymentBillIds), null, null);
        Map<Long, List<FmsPaymentBillMergeVo>> mergePaymentApplyBillMap = mergePaymentBillIdByRelation.stream()
                .collect(Collectors.groupingBy(FmsPaymentBillMergeVo::getMergeBillId));
        // 取出子单+不是合并单
        Map<Boolean, List<FmsPaymentBillBase>> partitioningBy = paymentBillBases.stream()
                .collect(Collectors.partitioningBy(bill -> bill.getIsSubBill() || !mergePaymentApplyBillMap.containsKey(bill.getBillId())));
        // 母单
        List<FmsPaymentBillBase> parentBillBases = partitioningBy.get(false);
        // 取出子单
        List<FmsPaymentBillBase> childBillBases = partitioningBy.get(true);
//        Map<Long, List<FmsPaymentRelationBill>> relationToBillMap = paymentRelationBills.stream().collect(Collectors.groupingBy(FmsPaymentRelationBill::getBillId));
        // 1.更新关联订单状态
        cancelRelationBill(wholeCancelRelationBills, mergePaymentBillIdByRelation);
        // 所有的关联订单
        List<FmsPaymentRelationBill> allRelationBills = getPaymentRelationBillsByPaymentId(paymentBillIds);
        Map<Long, List<FmsPaymentRelationBill>> allRelationBillMap = allRelationBills.stream()
                .collect(Collectors.groupingBy(FmsPaymentRelationBill::getBillId));
        // 付款单id->金额对象
//        Map<Long, BigDecimal> billIdToCancelAmountVoMap = getBillIdToCancelAmount(paymentRelationBills, cancelAmountVos);
        // 关闭审批
        cancelProcess(paymentBillBases, allRelationBillMap);
//        // 新增付款单红单
//        List<FmsPaymentBillBase> paymentInsertBatch = new ArrayList<>();
//        // 红单关联订单
//        List<FmsPaymentRelationBill> relationBillInsertBatch = new ArrayList<>();
//        // 新增红单溯源信息
//        List<WmsOrderTrace> wmsOrderTraces = new ArrayList<>();
        // 作废的单据
        Set<Long> cancelPaymentBillIds = new HashSet<>();
        // 异常的单据
        Set<Long> abnormalPaymentBillIds = new HashSet<>();
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateType) && CollUtil.isNotEmpty(childBillBases)) {
            for (FmsPaymentBillBase paymentBillBase : childBillBases) {
                Long billId = paymentBillBase.getBillId();
                List<FmsPaymentRelationBill> fmsPaymentRelationBillList = allRelationBillMap.get(billId);
//                List<FmsPaymentRelationBill> fmsPaymentRelationBills = relationToBillMap.get(billId);
                // 上游是否整单作废
                if (wholeCancelCancelBillIds.contains(billId)) {
                    // 已完成-冲红
                    if (!paymentBillBase.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
//                        buildRedBill(paymentBillBase, billIdToCancelAmountVoMap.get(billId), paymentInsertBatch,
//                                relationBillInsertBatch, wmsOrderTraces, fmsPaymentRelationBills);
//                    } else {
                        // 付款单整单作废,关联单据必须是全部作废才作废
                        boolean isCancelRelation = fmsPaymentRelationBillList.stream().allMatch(f -> f.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue()));
                        if (isCancelRelation) {
                            cancelPaymentBillIds.add(billId);
                        }
                    } else {
                        // 如果未被红冲，标记异常标
                        if (Boolean.FALSE.equals(paymentBillBase.getIsRedReverse())) {
                            abnormalPaymentBillIds.add(billId);
                        }
                    }
                } else if (partCancelBillIds.contains(billId)) {
                    // 上游部分作废
                    // 已完成-冲红
                    if (!paymentBillBase.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
//                        buildRedBill(paymentBillBase, billIdToCancelAmountVoMap.get(billId), paymentInsertBatch,
//                                relationBillInsertBatch, wmsOrderTraces, fmsPaymentRelationBills);
//                    } else {
                        // 付款单整单作废,关联单据必须是全部作废才作废
                        boolean isCancelRelation = fmsPaymentRelationBillList.stream().allMatch(f -> f.getIsCancel().equals(BizOrderIsCancelEnum.CANCEL.getValue()));
                        if (isCancelRelation) {
                            cancelPaymentBillIds.add(billId);
                        }
                    } else {
                        // 如果未被红冲，标记异常标
                        if (Boolean.FALSE.equals(paymentBillBase.getIsRedReverse())) {
                            abnormalPaymentBillIds.add(billId);
                        }
                    }
                }
            }
        }
        if (CollUtil.isNotEmpty(cancelPaymentBillIds)) {
            cancelPaymentBill(cancelPaymentBillIds);
        }
        // 作废合并单据
        if (BizOrderOperateTypeEnum.CANCEL.equals(operateType)) {
            doCancelMergeBill(parentBillBases, excludeBillStatusList);
        }
        // 批量更新异常状态
        if (CollUtil.isNotEmpty(abnormalPaymentBillIds)) {
            messageLogicHandle(abnormalPaymentBillIds, purchaseIds);
            update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getIsAbnormal, Boolean.TRUE)
                    .in(FmsPaymentBillBase::getBillId, abnormalPaymentBillIds));
        }
    }

    private void messageLogicHandle(Set<Long> abnormalPaymentBillIds, Set<Long> purchaseIds) {
        List<FmsPaymentBillBase> fmsPaymentBillBases = paymentBillBaseService.listByIds(abnormalPaymentBillIds);
        Map<Long, FmsPaymentBillBase> paymentMap = fmsPaymentBillBases.stream()
                .collect(Collectors.toMap(FmsPaymentBillBase::getBillId, Function.identity(), (v1, v2) -> v1));
        // 根据付款单id查询关联的上游是付款申请单的单据
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .in(FmsPaymentRelationBill::getBillId, abnormalPaymentBillIds));
        Map<Long, List<FmsPaymentRelationBill>> paymentRelationBillMap = relationBills.stream().collect(Collectors.groupingBy(FmsPaymentRelationBill::getBillId));
        paymentRelationBillMap.forEach((k, v) -> {
            List<Long> relationId = v.stream().map(FmsPaymentRelationBill::getRelationId).filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(relationId)) {
                // 根据上游单据ID查询对应的付款申请单
                List<FmsApplyBillRelationOrder> relationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getBillId, relationId)
                        .eq(FmsApplyBillRelationOrder::getBillType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue())
                        .eq(FmsApplyBillRelationOrder::getRelationBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                        .eq(FmsApplyBillRelationOrder::getIsPurExpense, true));
                if (CollUtil.isNotEmpty(relationOrders)) {
                    Map<Long, FmsApplyBillRelationOrder> collect = relationOrders.stream()
                            .collect(Collectors.toMap(FmsApplyBillRelationOrder::getRelationId, Function.identity(), (v1, v2) -> v1));
                    // 发送消息purchaseIds

                    if (paymentMap.containsKey(k)) {
                        FmsPaymentBillBase fmsPaymentBillBase = paymentMap.get(k);
                        collect.forEach((k1, v1) -> pushMessageForPaymentCreators(v1, fmsPaymentBillBase, purchaseIds));
                    }
                }
            }
        });
    }

    private static void pushMessageForPaymentCreators(FmsApplyBillRelationOrder v1, FmsPaymentBillBase fmsPaymentBillBase, Set<Long> purchaseIds) {
        if (!purchaseIds.contains(v1.getRelationId())) {
            return;
        }
        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(fmsPaymentBillBase.getCreateBy()));
        messagePushParam.setOrgId(fmsPaymentBillBase.getOrgId());
        messagePushParam.setTenantId(fmsPaymentBillBase.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{fmsPaymentBillBase.getBillCode(), v1.getRelationCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.addMessageJump(fmsPaymentBillBase.getBillId(),
                BizSourceBillTypeEnum.PAYMENT_BILL,
                fmsPaymentBillBase.getBillCode(),
                fmsPaymentBillBase.getCreateBy());
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(v1.getRelationId(),
                BizSourceBillTypeEnum.PURCHASE_ORDER,
                v1.getRelationCode(),
                v1.getRelationById()));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.PURCHASE_ORDER_CANCEL_FOR_PAYMENT_BILL_MSG, messagePushParam);
    }

    /**
     * 校验单据是否可作废/关闭
     *
     * @param parentOrderIds  上一级订单id集合
     * @param operateTypeEnum 操作类型
     */
    public void checkOrderCancel(Set<Long> parentOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        List<Long> paymentBillIds = getPaymentBillIdByRelation(parentOrderIds, Boolean.FALSE);
        if (CollUtil.isEmpty(paymentBillIds)) {
            return;
        }
        List<FmsPaymentBillBase> paymentBillBases = paymentBillBaseService.list(new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getBillId, paymentBillIds));
        for (FmsPaymentBillBase paymentBillBase : paymentBillBases) {
            // 应付总额！= 实付总额
            if (!Objects.equals(paymentBillBase.getActuallyAmount(), paymentBillBase.getPayableAmount())) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_PAYABLE_NOT_EQUAL_ACTUALLY);
            }
            // 应付币别 != 实付币别
            if (!Objects.equals(paymentBillBase.getActuallyCurrencyName(), paymentBillBase.getCurrencyName())) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_CURRENCY_PAYABLE_NOT_EQUAL_ACTUALLY);
            }
        }
        // 检查是否冻结中
        checkIsFreeze(paymentBillBases, operateTypeEnum);
    }

    public void checkIsFreeze(List<FmsPaymentBillBase> checkPaymentApplyBillBases, BizOrderOperateTypeEnum operateTypeEnum) {
        List<FmsPaymentBillBase> freezingOrders = checkPaymentApplyBillBases.stream().filter(FmsPaymentBillBase::getOrderFreezeStatus)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(freezingOrders)) {
            String freezingOrderCodes = freezingOrders.stream().map(FmsPaymentBillBase::getBillCode).collect(Collectors.joining(StrPool.COMMA));
            throw new ServiceException(OrderCancelErrorCode.ORDER_FREEZING_FORBID_CLOSE, freezingOrderCodes, operateTypeEnum.getOperateType());
        }
    }

    public List<Long> getPaymentBillIdByRelation(Set<Long> parentOrderIds, boolean excludeCompleted) {
        // 获取关联订单
        List<FmsPaymentRelationBill> relationBills = getPaymentRelationBillsByParentId(parentOrderIds, excludeCompleted);
        if (CollUtil.isEmpty(relationBills)) {
            return CollUtil.newArrayList();
        }
        // 获取关联订单对应的付款申请单
        return relationBills.stream().map(FmsPaymentRelationBill::getBillId).toList();
    }

    /**
     * 获取关联订单
     *
     * @param parentOrderIds 上一级订单id集合
     * @return {@link List }<>
     */
    public List<FmsPaymentRelationBill> getPaymentRelationBillsByParentId(Set<Long> parentOrderIds, boolean excludeCompleted) {
        List<Integer> statusList = Lists.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue());
        if (!excludeCompleted) {
            statusList.add(BizOrderStatusEnum.EXECUTE.getValue());
            statusList.add(BizOrderStatusEnum.COMPLETED.getValue());
        }
        return relationBillService.getBaseMapper().getPaymentRelationBillsByParentId(Lists.newArrayList(parentOrderIds), statusList);
    }

    /**
     * 获取关联订单
     *
     * @param paymentIds 付款单id集合
     * @return {@link List }<>
     */
    public List<FmsPaymentRelationBill> getPaymentRelationBillsByPaymentId(Set<Long> paymentIds) {
        return relationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsPaymentRelationBill>().in(FmsPaymentRelationBill::getBillId, paymentIds));
    }

    /**
     * 撤销审批流程
     *
     * @param paymentApplyBillBases 付款申请单
     * @param allRelationBillMap    所有关联订单
     */
    public void cancelProcess(List<FmsPaymentBillBase> paymentApplyBillBases, Map<Long, List<FmsPaymentRelationBill>> allRelationBillMap) {
        // 适配关联订单既有作废,又有关闭的情况
        List<Long> pendingIds = paymentApplyBillBases.stream()
                .filter(item -> Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), item.getBillStatus()) &&
                        Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()) &&
                        allRelationBillMap.get(item.getBillId()).stream().allMatch(r -> Objects.equals(r.getIsCancel(), BizOrderIsCancelEnum.CANCEL.getValue())))
                .map(FmsPaymentBillBase::getBillId).toList();
        if (CollUtil.isEmpty(pendingIds)) {
            return;
        }
        processOperation.batchCancel(pendingIds);
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .in(FmsPaymentBillBase::getBillId, pendingIds)
        );
    }

    /**
     * 构建红单
     *
     * @param bill 待红冲的单据
     */
    public void buildRedBill(FmsPaymentBillBase bill, BigDecimal deductionAmount,
                             List<FmsPaymentBillBase> paymentInsertBatch, List<FmsPaymentRelationBill> relationBillInsertBatch,
                             List<WmsOrderTrace> wmsOrderTraces, List<FmsPaymentRelationBill> fmsPaymentRelationBillList) {
        // 如果上游是部分作废时，需要获取部分的金额
        FmsPaymentBillBase paymentBillInsert = new FmsPaymentBillBase();
        BeanUtil.copyProperties(bill, paymentBillInsert);
        paymentBillInsert.setBillId(IdWorker.getId());
        paymentBillInsert.setIsRedBill(Boolean.TRUE);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL, BizSourceBillTypeEnum.PAYMENT_BILL,
                paymentBillInsert.getBillId(), "", paymentBillInsert.getOrgId(), paymentBillInsert.getTenantId());
        paymentBillInsert.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        BigDecimal actuallyAmount = Objects.isNull(deductionAmount) ? bill.getActuallyAmount() : deductionAmount;
        paymentBillInsert.setActuallyAmount(actuallyAmount.negate());
        BigDecimal payableAmount = Objects.isNull(deductionAmount) ? bill.getPayableAmount() : deductionAmount;
        paymentBillInsert.setPayableAmount(payableAmount.negate());
        paymentBillInsert.setRedSourceBillId(bill.getBillId());
        paymentBillInsert.setRedSourceBillCode(bill.getBillCode());
        paymentBillInsert.setIsSubBill(Boolean.FALSE);
        Date now = new Date();
        paymentBillInsert.setCreateTime(now);
        paymentBillInsert.setUpdateTime(now);
        paymentInsertBatch.add(paymentBillInsert);
        // 红单关联订单
        for (FmsPaymentRelationBill relationBill : fmsPaymentRelationBillList) {
            FmsPaymentRelationBill relationBillInsert = new FmsPaymentRelationBill();
            BeanUtil.copyProperties(relationBill, relationBillInsert);
            relationBillInsert.setBillId(paymentBillInsert.getBillId());
            relationBillInsert.setId(IdWorker.getId());
            relationBillInsert.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            relationBillInsertBatch.add(relationBillInsert);
        }
        // 订单溯源
        WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
        wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
        wmsOrderTrace.setOrderId(paymentBillInsert.getBillId());
        wmsOrderTrace.setOrderCode(paymentBillInsert.getBillCode());
        wmsOrderTrace.setPreOrderId(bill.getBillId());
        wmsOrderTrace.setTraceTime(System.currentTimeMillis());
        wmsOrderTraces.add(wmsOrderTrace);
        // 附件
        paymentBillBaseService.mergeFiles(Lists.newArrayList(bill.getBillId()), bill.getCreateBy(), paymentBillInsert);
    }

    public Map<Boolean, List<FmsPaymentRelationBill>> getIsWholeCancelCancelRelationBillMap(List<FmsPaymentRelationBill> paymentRelationBills,
                                                                                            Map<Long, FmsPaymentBillCancelAmountVo> cancelAmontVoMap) {
        return paymentRelationBills.stream().collect(Collectors.partitioningBy(relationBill -> {
            if (cancelAmontVoMap.containsKey(relationBill.getRelationId())) {
                FmsPaymentBillCancelAmountVo paymentBillCancelAmountVo = cancelAmontVoMap.get(relationBill.getRelationId());
                return paymentBillCancelAmountVo.getIsWholeCancel();
            } else {
                return Boolean.FALSE;
            }
        }));
    }

    public Map<Long, BigDecimal> getBillIdToCancelAmount(List<FmsPaymentRelationBill> paymentRelationBills,
                                                         List<FmsPaymentBillCancelAmountVo> cancelAmountVos) {
        // 取出付款单id->作废金额对象
        Map<Long, FmsPaymentBillCancelAmountVo> relationIdToCancelAmountVoMap = cancelAmountVos.stream()
                .collect(Collectors.toMap(FmsPaymentBillCancelAmountVo::getOrderId, Function.identity(), (existing, replacement) -> existing));
        return paymentRelationBills.stream()
                .collect(Collectors.groupingBy(
                        FmsPaymentRelationBill::getBillId,
                        Collectors.mapping(
                                bill -> relationIdToCancelAmountVoMap.getOrDefault(bill.getRelationId(), null),
                                Collectors.filtering(Objects::nonNull,
                                        Collectors.mapping(FmsPaymentBillCancelAmountVo::getDeductionAmount,
                                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                                )
                        )));
    }

    /**
     * 作废关联订单(根据上游的关联订单 采购/物流结算的状态来判断)
     * 如果 状态全是作废，关联打作废标记
     * 如果 状态存在关闭，关联打关闭标记
     *
     * @param wholeCancelRelationBills 整单作废的关联订单
     */
    public void cancelRelationBill(List<FmsPaymentRelationBill> wholeCancelRelationBills, List<FmsPaymentBillMergeVo> mergePaymentBillIdByRelation) {
        if (CollUtil.isNotEmpty(wholeCancelRelationBills)) {
            log.info("作废关联订单数据:{}", wholeCancelRelationBills);
            // 子单-> 母单
            Map<Long, Long> childToParentMap = new HashMap<>();
            if (CollUtil.isNotEmpty(mergePaymentBillIdByRelation)) {
                childToParentMap = mergePaymentBillIdByRelation.stream()
                        .collect(Collectors.toMap(FmsPaymentBillBase::getBillId, FmsPaymentBillMergeVo::getMergeBillId, (existing, replacement) -> existing));
            }
            Set<Long> parentBills = new HashSet<>(childToParentMap.values());
            // 拿出所有的子单
            Set<Long> paymentIds = wholeCancelRelationBills.stream().map(FmsPaymentRelationBill::getBillId)
                    .filter(billId -> !parentBills.contains(billId)).collect(toSet());
            // 根据源头单据状态获取标记
            Map<BizOrderIsCancelEnum, List<Long>> orderIsCancelMap = getSourceStatusByPaymentIds(paymentIds);
            for (Map.Entry<BizOrderIsCancelEnum, List<Long>> entry : orderIsCancelMap.entrySet()) {
                BizOrderIsCancelEnum sourceOrderIsCancel = entry.getKey();
                // 子单
                List<Long> cancelPaymentIds = entry.getValue();
                // 母单
                Set<Long> cancelParentIds = childToParentMap.entrySet().stream().filter(c -> cancelPaymentIds.contains(c.getKey()))
                        .map(Map.Entry::getValue).collect(Collectors.toSet());
                // 要作废/关闭的关联单据
                List<Long> cancelIds = wholeCancelRelationBills.stream()
                        .filter(relationBill -> cancelPaymentIds.contains(relationBill.getBillId()) || cancelParentIds.contains(relationBill.getBillId()))
                        .map(FmsPaymentRelationBill::getId).collect(Collectors.toList());
                relationBillService.updateIsCancel(cancelIds, sourceOrderIsCancel.getValue());
            }
        }
    }

    public void cancelPaymentBill(Set<Long> cancelPaymentBillIds) {
        log.info("作废付款单订单数据:{}", cancelPaymentBillIds);
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(FmsPaymentBillBase::getBillId, cancelPaymentBillIds));
    }

    public List<FmsPaymentBillBase> getPaymentBillsByBillId(Set<Long> paymentBillIds, BizOrderOperateTypeEnum operateType) {
        LambdaQueryWrapper<FmsPaymentBillBase> paymentBillWrapper = new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getBillId, paymentBillIds);
        return paymentBillBaseService.list(paymentBillWrapper);
    }

    /**
     * 作废合并单据
     *
     * @param parentBillBases 合并单据
     */
    public void doCancelMergeBill(List<FmsPaymentBillBase> parentBillBases, List<Integer> excludeBillStatusList) {
        if (CollUtil.isNotEmpty(parentBillBases)) {
            // 母单得所有子单
            List<Long> parentBillIds = parentBillBases.stream().map(FmsPaymentBillBase::getBillId).toList();
            List<FmsPaymentBillMergeVo> mergePaymentBillIdByRelation = paymentBillBaseService.getMergePaymentBillIdByRelation(parentBillIds, null, excludeBillStatusList);
            Map<Long, List<FmsPaymentBillMergeVo>> mergePaymentApplyBillMap = mergePaymentBillIdByRelation.stream()
                    .collect(Collectors.groupingBy(FmsPaymentBillMergeVo::getMergeBillId));
            List<Long> cancelPaymentBillIds = new ArrayList<>();
            for (FmsPaymentBillBase paymentBillBase : parentBillBases) {
                Long billId = paymentBillBase.getBillId();
                List<FmsPaymentBillMergeVo> paymentBillMergeVos = mergePaymentApplyBillMap.get(billId);
                if (!paymentBillBase.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
                    boolean isAllCancel = paymentBillMergeVos.stream()
                            .allMatch(mergePaymentApplyBillBase -> mergePaymentApplyBillBase.getBillStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()));
                    if (isAllCancel) {
                        cancelPaymentBillIds.add(billId);
                    }
                }
            }
            if (CollUtil.isNotEmpty(cancelPaymentBillIds)) {
                log.info("作废母单，母单id:{}", cancelPaymentBillIds);
                update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                        .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                        .in(FmsPaymentBillBase::getBillId, cancelPaymentBillIds));
            }
        }
    }

    /**
     * 获取源头单据的订单状态
     *
     * @param paymentIds 付款单id集合
     * @return {@link List }<{@link Integer }>
     */
    public Map<BizOrderIsCancelEnum, List<Long>> getSourceStatusByPaymentIds(Set<Long> paymentIds) {
        Map<BizOrderIsCancelEnum, List<Long>> orderIsCancelMap = new HashMap<>();
        for (Long paymentId : paymentIds) {
            List<Integer> sourceOrderStatus = new ArrayList<>();
            List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTraceAll(SOURCE_BILL_TYPE, paymentId);
            // 如果源头存在销售，拿出全部的销售单据，过滤掉中间的采购
            if (wmsOrderTraces.stream().anyMatch(w -> SALE_BILL_TYPE.contains(w.getOrderType()))) {
                wmsOrderTraces = wmsOrderTraces.stream().filter(w -> SALE_BILL_TYPE.contains(w.getOrderType())).collect(Collectors.toList());
            }
            Map<Integer, Set<Long>> sourceOrederTypeMap = wmsOrderTraces.stream()
                    .collect(Collectors.groupingBy(WmsOrderTrace::getOrderType, Collectors.mapping(WmsOrderTrace::getOrderId, toSet())));
            for (Map.Entry<Integer, Set<Long>> entry : sourceOrederTypeMap.entrySet()) {
                Integer orderType = entry.getKey();
                Set<Long> sourceOrderIds = entry.getValue();
                if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(orderType)) {
                    // 采购单
                    List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService.listByIds(sourceOrderIds);
                    List<Integer> purchaseOrderStatus = purchaseOrderBases.stream().filter(purchaseOrderBase -> !purchaseOrderBase.getSubBill())
                            .map(BizPurchaseOrderBase::getOrderStatus).collect(Collectors.toList());
                    sourceOrderStatus.addAll(purchaseOrderStatus);
                } else if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(orderType)) {
                    // 内销单
                    List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.listByIds(sourceOrderIds);
                    List<Integer> domesticOrderStatus = domesticOrderBases.stream().map(BizDomesticOrderBase::getOrderStatus).collect(Collectors.toList());
                    sourceOrderStatus.addAll(domesticOrderStatus);
                } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderType)) {
                    // 出口单
                    List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.listByIds(sourceOrderIds);
                    List<Integer> exportOrderStatus = exportOrderBases.stream().map(BizExportOrderBase::getDocumentStatus).collect(Collectors.toList());
                    sourceOrderStatus.addAll(exportOrderStatus);
                }
            }
            if (CollUtil.isNotEmpty(sourceOrderStatus)) {
                //  判断是否全部为作废/作废中
                if (sourceOrderStatus.stream().allMatch(BizOrderStatusEnum.CANCEL_AND_TO_CANCEL_STATUS::contains)) {
                    if (orderIsCancelMap.containsKey(BizOrderIsCancelEnum.CANCEL)) {
                        orderIsCancelMap.get(BizOrderIsCancelEnum.CANCEL).add(paymentId);
                    } else {
                        orderIsCancelMap.put(BizOrderIsCancelEnum.CANCEL, Lists.newArrayList(paymentId));
                    }
                }
                // 判断是否存在关闭/关闭中
                if (sourceOrderStatus.stream().anyMatch(BizOrderStatusEnum.CLOSE_AND_TO_CLOSE_STATUS::contains)) {
                    if (orderIsCancelMap.containsKey(BizOrderIsCancelEnum.CLOSE)) {
                        orderIsCancelMap.get(BizOrderIsCancelEnum.CLOSE).add(paymentId);
                    } else {
                        orderIsCancelMap.put(BizOrderIsCancelEnum.CLOSE, Lists.newArrayList(paymentId));
                    }
                }
            }
        }
        return orderIsCancelMap;
    }
}

