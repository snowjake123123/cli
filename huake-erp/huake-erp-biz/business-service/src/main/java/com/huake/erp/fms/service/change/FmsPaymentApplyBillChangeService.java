package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsPaymentApplyBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-03-02
 */
@Service
@Slf4j
public class FmsPaymentApplyBillChangeService extends ServiceImpl<FmsPaymentApplyBillMapper, FmsPaymentApplyBillBase> {
    @Resource
    private FmsApplyBillRelationOrderService relationBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsPaymentBillChangeService paymentBillChangeService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizPurchaseOrderService bizPurchaseOrderService;

    /**
     * 校验内容 实付金额 > 变更后的订单金额;
     *
     * @param purchaseOrderId
     * @param diffResult
     * @throws ServiceException
     */
    public void checkPurchaseOrderRelateCompletedInvoice(Long purchaseOrderId, BizPurchaseChangeReqVo diffResult) throws ServiceException {
        // 校验入参非空
        if (purchaseOrderId == null || diffResult == null) {
            log.warn("采购订单校验入参为空，purchaseOrderId:{}，diffResult:{}", purchaseOrderId, diffResult);
            return;
        }

        // 查询当前采购订单关联的付款申请单生成的已完成的付款中包含的的实付金额
        List<FmsApplyBillRelationOrder> fmsPaymentBillBases = baseMapper.selectApplyAmountByPurchaseOrderId(purchaseOrderId);
        BigDecimal totalActuallyAmount = fmsPaymentBillBases.stream()
                .map(FmsApplyBillRelationOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (BigDecimal.ZERO.compareTo(totalActuallyAmount) == 0) {
            log.info("采购订单[{}]实付金额为0，跳过校验", purchaseOrderId);
            return;
        }

        // 获取本次变更的采购订单对应的本位币金额
        BizPurchaseOrderBase newBase = diffResult.getPurchaseOrderBase();
        if (newBase == null) {
            log.error("采购订单[{}]变更信息中未获取到基础订单数据", purchaseOrderId);
            return;
        }

        BigDecimal baseCurrencyAmount = newBase.getBaseCurrencyAmount();
        if (baseCurrencyAmount == null) {
            log.error("采购订单[{}]变更后的本位币金额为空", purchaseOrderId);
            return;
        }

        // 执行校验
        if (totalActuallyAmount.compareTo(baseCurrencyAmount) > 0) {
            log.error("采购订单[{}]已实付金额[{}]超过变更后本位币金额[{}]",
                    purchaseOrderId, totalActuallyAmount, totalActuallyAmount);
            throw new ServiceException(FmsErrorCode.ACTUAL_PAYMENT_AMOUNT_GREATER_REVISED_AMOUNT);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderForPurchaseOrderChangeWithBackward(Set<Long> purchaseOrderIds) {
        // 入参校验
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            log.info("FmsPaymentApplyBillChangeService::freezeOrderWithBackward: 采购订单ID集合为空，无需处理");
            return;
        }
        log.info("FmsPaymentApplyBillChangeService::freezeOrderWithBackward: 开始冻结采购订单关联单据，采购订单ID：{}", purchaseOrderIds);

        // 根据当前采购订单获取所有关联的付款申请单
        List<FmsApplyBillRelationOrder> relationPurchaseOrders = relationBillService.getRelationBillsByRelationOrderIds(purchaseOrderIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (CollUtil.isEmpty(relationPurchaseOrders)) {
            log.info("FmsPaymentApplyBillChangeService::freezeOrderWithBackward: 未查询到采购订单[{}]关联的付款申请单记录", purchaseOrderIds);
            return;
        }

        // 过滤出是采购费的关联订单的付款申请单id集合
        Set<Long> paymentApplyBillIds = new HashSet<>();
        Set<Long> applyBillRelationIds = new HashSet<>();
        for (FmsApplyBillRelationOrder relation : relationPurchaseOrders) {
            // 过滤采购费且ID非空的记录
            if (Boolean.TRUE.equals(relation.getIsPurExpense()) && relation.getBillId() != null) {
                paymentApplyBillIds.add(relation.getBillId());
            }
            if (relation.getId() != null) {
                applyBillRelationIds.add(relation.getId());
            }
        }

        // 付款申请单冻结
        if (CollUtil.isNotEmpty(paymentApplyBillIds)) {
            update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getOrderFreezeStatus, Boolean.TRUE)
                    .in(FmsPaymentApplyBillBase::getBillStatus, CollUtil.toList(BizOrderStatusEnum.UN_COMPLETED.getValue(),
                            BizOrderStatusEnum.EXECUTE.getValue(),
                            BizOrderStatusEnum.COMPLETED.getValue()))
                    .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));
        }

        // 关联的付款单冻结
        if (CollUtil.isNotEmpty(applyBillRelationIds)) {
            relationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .set(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.TRUE)
                    .in(FmsApplyBillRelationOrder::getId, applyBillRelationIds));
        }

        // 关联的付款单冻结
        if (CollUtil.isNotEmpty(paymentApplyBillIds)) {
            paymentBillChangeService.freezeOrderForPurchaseOrderChange(paymentApplyBillIds);
        }
    }

    /**
     * 解冻付款申请单及付款单
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderForPurchaseOrderChangeWithBackward(Set<Long> purchaseOrderIds) {
        log.info("FmsPaymentApplyBillChangeService::unFreezeOrderWithBackward: {}", purchaseOrderIds);
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }

        // 根据当前销售订单获取所有关联的付款申请单
        List<FmsApplyBillRelationOrder> relationPurchaseOrders = relationBillService.getRelationBillsByRelationOrderIds(purchaseOrderIds, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (CollUtil.isEmpty(relationPurchaseOrders)) {
            log.info("FmsPaymentApplyBillChangeService::freezeOrderWithBackward: 未查询到采购订单[{}]关联的付款申请单记录", purchaseOrderIds);
            return;
        }

        // 过滤出是采购费的关联订单的付款申请单id集合
        Set<Long> paymentApplyBillIds = new HashSet<>();
        Set<Long> applyBillRelationIds = new HashSet<>();
        for (FmsApplyBillRelationOrder relation : relationPurchaseOrders) {
            // 过滤采购费且ID非空的记录
            if (Boolean.TRUE.equals(relation.getIsPurExpense()) && relation.getBillId() != null) {
                paymentApplyBillIds.add(relation.getBillId());
            }
            if (relation.getId() != null) {
                applyBillRelationIds.add(relation.getId());
            }
        }

        // 付款申请单关联订单解冻
        if (CollUtil.isNotEmpty(applyBillRelationIds)) {
            relationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .set(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.FALSE)
                    .in(FmsApplyBillRelationOrder::getId, applyBillRelationIds));
        }

        // 如果没有需要解冻的订单，则直接返回
        if (CollUtil.isEmpty(paymentApplyBillIds)) {
            return;
        }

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

        // 付款申请单解除冻结
        update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds));

        // 关联的付款单解除冻结
        paymentBillChangeService.unFreezeOrder(paymentApplyBillIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePurchaseOrder(List<BizPurchaseChangeReqVo> diffResults,
                                    List<MessagePushParamVo> pushList,
                                    BizOrderChangeParamVo param) {
        log.info("【采购订单变更-付款申请单】开始处理，采购订单数量：{}", diffResults.size());
        if (CollUtil.isEmpty(diffResults)) {
            return;
        }
        for (BizPurchaseChangeReqVo diffResult : diffResults) {
            // 获取采购订单对应的付款申请单
            Long purchaseOrderId = diffResult.getPurchaseOrderId();
            // 获取采购订单作为关联的付款申请单
            List<FmsApplyBillRelationOrder> relationPurchaseOrders = relationBillService.getRelationBillsByRelationOrderIds(CollUtil.newHashSet(purchaseOrderId),
                    BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            if (CollUtil.isEmpty(relationPurchaseOrders)) {
                log.info("【采购订单变更】-付款申请单未查询到采购订单[{}]关联的付款申请单记录， 提前结束", purchaseOrderId);
                continue;
            }

            // 过滤出是采购费的关联订单的付款申请单id集合
            Set<Long> paymentApplyBillIds = new HashSet<>();
            for (FmsApplyBillRelationOrder relation : relationPurchaseOrders) {
                // 过滤采购费且ID非空的记录
                if (Boolean.TRUE.equals(relation.getIsPurExpense()) && relation.getBillId() != null) {
                    paymentApplyBillIds.add(relation.getBillId());
                }
            }
            if (CollUtil.isEmpty(paymentApplyBillIds)) {
                log.info("【采购订单变更】-付款申请单，未查询到采购订单[{}]关联的采购费付款申请单记录", purchaseOrderId);
                continue;
            }

            // 获取采购订单对应的实付金额
            BizPurchaseOrderBase newBase = diffResult.getPurchaseOrderBase();
            // 获取本次变更的采购订单对应的本位币金额
            if (newBase == null) {
                log.error("【采购订单变更】-付款申请单，采购订单[{}]变更信息中未获取到基础订单数据", purchaseOrderId);
                continue;
            }
            BigDecimal totalOrderAmount = newBase.getTotalOrderAmount();
            if (totalOrderAmount == null) {
                log.error("【采购订单变更】-付款申请单，采购订单[{}]变更后的总金额为空", purchaseOrderId);
                continue;
            }

            // 查询有用的付款申请单
            List<FmsPaymentApplyBillBase> paymentApplyBillBases = baseMapper.selectList(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                    .in(FmsPaymentApplyBillBase::getBillId, paymentApplyBillIds)
                    .eq(FmsPaymentApplyBillBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue()));
            if (CollUtil.isEmpty(paymentApplyBillBases)) {
                log.info("【采购订单变更】-付款申请单，未查询到采购订单[{}]关联的付款申请单基础信息", purchaseOrderId);
                continue;
            }

            // 按照状态分类处理
            Map<Integer, List<FmsPaymentApplyBillBase>> billStatusPaymentApplyBillMap = paymentApplyBillBases.stream().collect(Collectors.groupingBy(FmsPaymentApplyBillBase::getBillStatus));
            List<Long> needDeleteIds = new ArrayList<>();
            // 收集本次作废的付款申请单id，用于回滚采购订单的申请单状态
            Set<Long> voidApplyBillIds = new HashSet<>();
            //  已完成状态：删除+更新金额
            if (billStatusPaymentApplyBillMap.containsKey(BizOrderStatusEnum.COMPLETED.getValue())) {
                List<FmsPaymentApplyBillBase> completedApplyBill = billStatusPaymentApplyBillMap.get(BizOrderStatusEnum.COMPLETED.getValue());
                log.info("【采购订单变更】-付款申请单，已采购订单[{}]，已完成的付款申请单数量:{}", purchaseOrderId, completedApplyBill.size());
                Set<Long> completedApplyBillIds = completedApplyBill.stream().map(FmsPaymentApplyBillBase::getBillId).collect(Collectors.toSet());
                Map<Long, Long> applyBillCreateMap = completedApplyBill.stream().collect(Collectors.toMap(FmsPaymentApplyBillBase::getBillId, FmsPaymentApplyBillBase::getCreateBy));
                // 调用付款单相关变更处理（独立事务）
                List<Long> removedApplyBillIds = paymentBillChangeService.changePurchaseOrder(completedApplyBillIds, applyBillCreateMap, pushList, param);

                // 因付款单删除而处理的已完成付款申请单必有创建人，直接作废
                voidApplyBills(removedApplyBillIds);
                voidApplyBillIds.addAll(removedApplyBillIds);

                // 过滤出不需要作废，但是需要修改订单金额的付款申请单
                List<Long> needUpdatedApplyBillIds = completedApplyBillIds.stream()
                        .filter(id -> !removedApplyBillIds.contains(id)).collect(Collectors.toList());
                if (CollUtil.isNotEmpty(needUpdatedApplyBillIds)) {
                    List<FmsApplyBillRelationOrder> updateRelations = relationPurchaseOrders.stream().filter(relation -> needUpdatedApplyBillIds.contains(relation.getBillId())).toList();
                    if (CollUtil.isNotEmpty(updateRelations)) {
                        for (FmsApplyBillRelationOrder fmsApplyBillRelationOrder : updateRelations) {
                            fmsApplyBillRelationOrder.setRelationAmount(newBase.getTotalOrderAmount());
                            fmsApplyBillRelationOrder.setRelationCurrency(newBase.getCurrencyName());
                            fmsApplyBillRelationOrder.setBaseCurrencyAmount(newBase.getBaseCurrencyAmount());
                        }
                        relationBillService.updateBatchById(updateRelations);
                        log.info("【采购订单变更-付款申请单】采购订单[{}]更新{}条付款申请单关联金额", purchaseOrderId, updateRelations.size());
                    }

                    // 修改信息 消息推送
                    messagePush(completedApplyBill, needUpdatedApplyBillIds, param, pushList, MessageKeyEnum.ORDER_CHANGE_MSG);
                }
            }

            // 已执行状态：撤回流程+作废（执行中的付款申请单必有创建人，直接作废）
            if (billStatusPaymentApplyBillMap.containsKey(BizOrderStatusEnum.EXECUTE.getValue())) {
                List<FmsPaymentApplyBillBase> executeApplyBill = billStatusPaymentApplyBillMap.get(BizOrderStatusEnum.EXECUTE.getValue());
                log.info("【采购订单变更】-付款申请单，已采购订单[{}]，执行中的付款申请单数量:{}", purchaseOrderId, executeApplyBill.size());
                List<Long> executeApplyBillIds = executeApplyBill.stream().map(FmsPaymentApplyBillBase::getBillId).collect(Collectors.toList());
                if (CollUtil.isNotEmpty(executeApplyBillIds)) {
                    // 流程撤回
                    processOperation.batchCancel(executeApplyBillIds);
                    // 作废并重置流程状态为未提交
                    baseMapper.update(null, new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                            .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                            .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                            .in(FmsPaymentApplyBillBase::getBillId, executeApplyBillIds));
                    // 同步作废关联单据，与标准作废路径保持一致
                    voidApplyRelationOrders(executeApplyBillIds);
                    voidApplyBillIds.addAll(executeApplyBillIds);
                }
            }

            // 未完成状态：创建人不为空且非系统创建的作废，创建人为空或系统创建的删除
            if (billStatusPaymentApplyBillMap.containsKey(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                List<FmsPaymentApplyBillBase> unCompletedApplyBill = billStatusPaymentApplyBillMap.get(BizOrderStatusEnum.UN_COMPLETED.getValue());
                log.info("【采购订单变更】-付款申请单，已采购订单[{}]，未完成的付款申请单数量:{}", purchaseOrderId, unCompletedApplyBill.size());
                List<Long> voidIds = unCompletedApplyBill.stream()
                        .filter(bill -> Objects.nonNull(bill.getCreateBy())
                                && !CommonConstants.SYSTEM_BY.equals(bill.getCreateBy()))
                        .map(FmsPaymentApplyBillBase::getBillId).collect(Collectors.toList());
                voidApplyBills(voidIds);
                voidApplyBillIds.addAll(voidIds);
                unCompletedApplyBill.stream()
                        .filter(bill -> Objects.isNull(bill.getCreateBy())
                                || CommonConstants.SYSTEM_BY.equals(bill.getCreateBy()))
                        .map(FmsPaymentApplyBillBase::getBillId)
                        .forEach(needDeleteIds::add);
            }

            // 执行删除操作（被删除的付款申请单均为无创建人/系统创建的单据，无可通知的制单人，不推送删除消息）
            // 注意：删除回滚会物理删除关联单据，作废回滚必须在其之后执行，保证重算时作废单已被正确排除
            deleteApplyBills(purchaseOrderId, needDeleteIds);

            // 作废的付款申请单回滚关联采购订单的申请单状态（未生成/部分生成/已生成）
            rollbackOrderRequestStatus(purchaseOrderId, voidApplyBillIds);
        }
    }

    /**
     * 作废付款申请单后回滚关联采购订单的申请单状态
     * 合并生成的付款申请单可能关联多个采购订单，需要一并回滚
     *
     * @param purchaseOrderId 当前变更的采购订单id
     * @param voidBillIds     本次作废的付款申请单id集合
     */
    private void rollbackOrderRequestStatus(Long purchaseOrderId, Set<Long> voidBillIds) {
        if (CollUtil.isEmpty(voidBillIds)) {
            return;
        }
        // 查询被作废付款申请单关联的所有采购订单（包含当前订单及合并场景下的其他订单）
        List<FmsApplyBillRelationOrder> voidRelationOrders = relationBillService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, voidBillIds)
                .eq(FmsApplyBillRelationOrder::getBillType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue()));
        List<Long> affectedOrderIds = voidRelationOrders.stream()
                .map(FmsApplyBillRelationOrder::getRelationId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(affectedOrderIds)) {
            log.info("【采购订单变更】-付款申请单，作废付款申请单[{}]未查询到关联的采购订单，跳过申请单状态回滚", voidBillIds);
            return;
        }
        log.info("【采购订单变更】-付款申请单，作废付款申请单[{}]，回滚采购订单[{}]的申请单状态", voidBillIds, affectedOrderIds);
        bizPurchaseOrderService.updateOrdersRequestStatusForVoid(affectedOrderIds, new ArrayList<>(voidBillIds));
    }

    /**
     * 执行付款申请单删除：合并场景回写其余采购订单的申请单状态，并级联删除相关数据
     *
     * @param purchaseOrderId 采购订单id
     * @param needDeleteIds   待删除的付款申请单id集合
     */
    private void deleteApplyBills(Long purchaseOrderId, List<Long> needDeleteIds) {
        if (CollUtil.isEmpty(needDeleteIds)) {
            return;
        }
        // 逻辑缺失补充： 待删除的付款申请单，如果是多个采购订单合并生成，此处由于其中一个单子的变更引发的主单删除，需要修改其余关联采购订单的申请单状态
        // 查询待删除订单是否存在多个不同源单的关联订单
        List<FmsApplyBillRelationOrder> allDeleteOrdersRelationOrders = relationBillService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getBillId, needDeleteIds)
                .eq(FmsApplyBillRelationOrder::getBillType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue()));
        List<Long> affectedOrderIds = allDeleteOrdersRelationOrders.stream()
                .filter(relation -> !relation.getRelationId().equals(purchaseOrderId))
                .map(FmsApplyBillRelationOrder::getRelationId)
                .distinct()
                .toList();

        // 修改受影响的采购订单的付款单状态，并且同步确认单据的单据状态
        if (CollUtil.isNotEmpty(affectedOrderIds)) {
            bizPurchaseOrderService.updateOrdersRequestStatus(affectedOrderIds, needDeleteIds);
        }

        log.info("【采购订单变更】-付款申请单，采购订单[{}]删除付款申请单[{}]，数量：{}", purchaseOrderId, needDeleteIds, needDeleteIds.size());
        // 删除关联订单
        relationBillService.deleteRelationsByBillIds(needDeleteIds);
        // 删除基本信息
        baseMapper.deleteByIds(needDeleteIds);
        // 删除附件信息
        sysFileService.deleteFileByObjIds(needDeleteIds);
        //删除溯源记录
        orderTraceService.delete(needDeleteIds);
        // 删除内部备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(needDeleteIds, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
    }

    /**
     * 将付款申请单状态变更为已作废，并同步作废其关联单据
     *
     * @param billIds 付款申请单id集合
     */
    private void voidApplyBills(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(FmsPaymentApplyBillBase::getBillId, billIds));
        voidApplyRelationOrders(billIds);
    }

    /**
     * 作废付款申请单的关联单据
     * 与标准作废路径doCancelOrder保持一致：只更新主单状态会导致关联单据isCancel仍为正常，
     * 被按isCancel判断有效性的申请单状态重算逻辑误算
     *
     * @param billIds 作废的付款申请单id集合
     */
    private void voidApplyRelationOrders(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        relationBillService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .set(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue())
                .set(FmsApplyBillRelationOrder::getCancelTime, new Date())
                .in(FmsApplyBillRelationOrder::getBillId, billIds));
    }

    private void messagePush(List<FmsPaymentApplyBillBase> scopeBills,
                             List<Long> needMessageApplyBillIds,
                             BizOrderChangeParamVo param,
                             List<MessagePushParamVo> pushList,
                             MessageKeyEnum orderChangeMsg) {
        List<FmsPaymentApplyBillBase> needPushApplyBill = scopeBills.stream().filter(applyBill -> needMessageApplyBillIds.contains(applyBill.getBillId())).toList();
        Map<Long, List<FmsPaymentApplyBillBase>> userPaymentApplyMap = needPushApplyBill.stream().collect(Collectors.groupingBy(FmsPaymentApplyBillBase::getCreateBy));
        Locale locale = UserLocaleContextHolder.getLocale();
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        Integer billTypeValue = BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        // 封装推送消息
        for (Map.Entry<Long, List<FmsPaymentApplyBillBase>> entry : userPaymentApplyMap.entrySet()) {
            Long userId = entry.getKey();
            List<FmsPaymentApplyBillBase> messageOrders = entry.getValue();
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(),
                    billType, CollUtil.join(messageOrders.stream()
                    .map(FmsPaymentApplyBillBase::getBillCode).toList(), StrPool.COMMA)};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.newArrayList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();

            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            if (orderChangeMsg.getMsgKey().equals(MessageKeyEnum.ORDER_CHANGE_MSG.getMsgKey())) {
                messageOrders.forEach(order -> messageJumpParamVos.add(new MessageJumpParamVo(order.getBillId(),
                        billTypeValue, order.getBillCode(), userId)));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(orderChangeMsg, pushParam));
        }
    }
}
