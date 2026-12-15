package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsPaymentBillBaseMapper;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.service.FmsPaymentBillMergeRelationService;
import com.huake.erp.fms.service.FmsPaymentRelationBillService;
import com.huake.erp.fms.vo.resp.FmsPaymentBillPageVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toSet;

/**
 * @author jiangzc
 * @since 2026-03-02
 */
@Service
@Slf4j
public class FmsPaymentBillChangeService extends ServiceImpl<FmsPaymentBillBaseMapper, FmsPaymentBillBase> {

    @Resource
    private FmsPaymentRelationBillService relationBillService;
    @Resource
    private FmsPaymentBillMergeRelationService mergeRelationService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private SysFileService sysFileService;

    @Resource
    private I18nConverter i18nConverter;


    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderForPurchaseOrderChange(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("FmsPaymentBillChangeService::freezeOrder: {}", parentOrderIds);
        // 获取关联订单信息
        List<FmsPaymentRelationBill> relationBills = getPaymentRelationBillsByParentId(parentOrderIds);
        if (CollUtil.isEmpty(relationBills)) {
            return;
        }
        // 获取关联订单对应的付款申请单
        Set<Long> paymentBillIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).collect(Collectors.toSet());
        // 付款单冻结
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(FmsPaymentBillBase::getBillStatus, CollUtil.toList(BizOrderStatusEnum.UN_COMPLETED.getValue(),
                        BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue()))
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
        log.info("FmsPaymentBillChangeService::unFreezeOrder: {}", parentOrderIds);
        // 获取关联订单信息
        List<FmsPaymentRelationBill> paymentRelationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .in(FmsPaymentRelationBill::getRelationId, parentOrderIds));
        if (CollUtil.isEmpty(paymentRelationBills)) {
            return;
        }
        doUnFreezeOrder(paymentRelationBills);
    }

    public void doUnFreezeOrder(List<FmsPaymentRelationBill> paymentRelationBills) {
        // 获取关联订单ID集合
        Set<Long> relationIds = paymentRelationBills.stream().map(FmsPaymentRelationBill::getId).collect(toSet());
        // 付款单关联订单解除冻结
        relationBillService.update(new LambdaUpdateWrapper<FmsPaymentRelationBill>()
                .set(FmsPaymentRelationBill::getOrderFreezeStatus, Boolean.FALSE)
                .in(FmsPaymentRelationBill::getId, relationIds));

        // 获取付款单ID集合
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

    public List<FmsPaymentRelationBill> getPaymentRelationBillsByParentId(Set<Long> parentOrderIds) {
        List<Integer> statusList = Lists.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue());
        return relationBillService.getBaseMapper().getPaymentRelationBillsByParentId(Lists.newArrayList(parentOrderIds), statusList);
    }

    @Transactional(rollbackFor = Exception.class)
    public List<Long> changePurchaseOrder(Set<Long> completedApplyBillIds,
                                          Map<Long, Long> applyBillCreateMap,
                                          List<MessagePushParamVo> pushList,
                                          BizOrderChangeParamVo param) {
        log.info("【采购订单变更】， 付款单相关变更开始。");
        if (CollUtil.isEmpty(completedApplyBillIds)) {
            log.info("待处理的付款申请单ID为空，直接返回空列表");
            return new ArrayList<>();
        }
        // 查询出关联订单 (注：此处合并单和子单会都查询出来)
        List<FmsPaymentRelationBill> relationBills = getPaymentRelationBillsByParentId(completedApplyBillIds);
        if (CollUtil.isEmpty(relationBills)) {
            log.info("【采购订单变更】，根据付款申请单id未查询到付款单的关联单据，付款单变更提前结束");
            return new ArrayList<>();
        }

        // 查询关联的付款单
        List<Long> billIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).toList();
        List<FmsPaymentBillBase> fmsPaymentBillBases = baseMapper.selectByIds(billIds);
        if (CollUtil.isEmpty(fmsPaymentBillBases)) {
            log.info("【采购订单变更】，未查询到付款单的基础信息，付款单变更提前结束");
            return new ArrayList<>();
        }

        // 付款单根据状态和创建人决定处理方式：创建人不为空且非系统创建的作废，创建人为空或系统创建的删除
        List<Long> handleBillIds = new ArrayList<>();
        List<Long> deleteBillIds = new ArrayList<>();
        List<Long> voidBillIds = new ArrayList<>();
        List<Long> executedBillIds = new ArrayList<>();

        for (FmsPaymentBillBase fmsPaymentBillBase : fmsPaymentBillBases) {
            if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(fmsPaymentBillBase.getBillStatus())) {
                handleBillIds.add(fmsPaymentBillBase.getBillId());
                if (Objects.nonNull(fmsPaymentBillBase.getCreateBy())
                        && !CommonConstants.SYSTEM_BY.equals(fmsPaymentBillBase.getCreateBy())) {
                    voidBillIds.add(fmsPaymentBillBase.getBillId());
                } else {
                    deleteBillIds.add(fmsPaymentBillBase.getBillId());
                }
            }
            if (BizOrderStatusEnum.EXECUTE.getValue().equals(fmsPaymentBillBase.getBillStatus())) {
                // 执行中的付款单必有创建人，撤回流程后直接作废
                handleBillIds.add(fmsPaymentBillBase.getBillId());
                executedBillIds.add(fmsPaymentBillBase.getBillId());
                voidBillIds.add(fmsPaymentBillBase.getBillId());
            }
        }

        // 流程撤回
        if (CollUtil.isNotEmpty(executedBillIds)) {
            log.info("【采购订单变更】，撤回付款单[{}]的审批流程", executedBillIds);
            processOperation.batchCancel(executedBillIds);
        }

        // 作废付款单，执行中的作废后流程状态重置为未提交
        if (CollUtil.isNotEmpty(voidBillIds)) {
            baseMapper.update(null, new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .in(FmsPaymentBillBase::getBillId, voidBillIds));
        }
        if (CollUtil.isNotEmpty(executedBillIds)) {
            baseMapper.update(null, new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(FmsPaymentBillBase::getBillId, executedBillIds));
        }

        // 查处所有的子单信息（存在则查询出来，不存在则返回空）
        if (CollUtil.isNotEmpty(handleBillIds)) {
            List<FmsPaymentBillPageVo> subOrderList = baseMapper.querySubOrderByParentOrderIds(handleBillIds);
            if (CollUtil.isNotEmpty(subOrderList)) {
                // 关联数据中存在母单
                List<Long> subOrderIds = subOrderList.stream().map(FmsPaymentBillPageVo::getBillId).toList();
                if (CollUtil.isNotEmpty(subOrderIds)) {
                    // 恢复子单为未合并状态，并且恢复为未完成、未提交状态
                    log.info("【采购订单变更】，恢复子单[{}]状态", subOrderIds);
                    baseMapper.update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                            .in(FmsPaymentBillBase::getBillId, subOrderIds)
                            .eq(FmsPaymentBillBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                            .set(FmsPaymentBillBase::getIsSubBill, Boolean.FALSE)
                            .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                            .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode()));
                    // 删除关联关系
                    List<Long> masterOrderIds = subOrderList.stream().map(FmsPaymentBillPageVo::getMasterOrderId).toList();
                    mergeRelationService.deleteRelationByMasterOrderIds(masterOrderIds);
                }
            }
        }

        // 执行删除付款单
        if (CollUtil.isNotEmpty(deleteBillIds)) {
            log.info("【采购订单变更】，删除付款单[{}]相关数据, 删除付款单数量：{}", deleteBillIds, deleteBillIds.size());
            // 删除关联订单
            relationBillService.deleteRelationBillsByPaymentBillIds(deleteBillIds);

            // 删除水单信息
            sysFileService.deleteFileByObjIds(deleteBillIds);

            // 删除订单信息
            baseMapper.deleteByIds(deleteBillIds);

            //删除溯源记录
            orderTraceService.delete(deleteBillIds);

            // 删除内部备注信息
            wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(deleteBillIds, BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
        }

        // 删除付款单消息推送
        List<FmsPaymentBillBase> deletedOrders
                = fmsPaymentBillBases.stream().filter(bill -> deleteBillIds.contains(bill.getBillId())).collect(Collectors.toList());
        buildDeleteMessages(deletedOrders, applyBillCreateMap, param, pushList);

        log.info("【采购订单变更】， 付款单相关变更结束。");
        // 过滤出需要处理的付款申请单， 返回：仅返回付款单被实际删除的，付款单仅作废的申请单保留更新金额
        List<Long> needDeleteApplyBillIds = relationBills.stream().filter(bill -> deleteBillIds.contains(bill.getBillId())).map(FmsPaymentRelationBill::getRelationId).toList();
        log.info("【采购订单变更】，付款单返回待删除的付款申请单[{}]， 数量：{}", needDeleteApplyBillIds, needDeleteApplyBillIds.size());
        return needDeleteApplyBillIds;
    }

    /**
     * 删除付款单消息推送：按付款申请单创建人分组推送
     *
     * @param deletedOrders      被删除的付款单
     * @param applyBillCreateMap 付款申请单id与创建人的映射
     * @param param              变更参数
     * @param pushList           消息推送集合
     */
    private void buildDeleteMessages(List<FmsPaymentBillBase> deletedOrders,
                                     Map<Long, Long> applyBillCreateMap,
                                     BizOrderChangeParamVo param,
                                     List<MessagePushParamVo> pushList) {
        if (CollUtil.isEmpty(deletedOrders)) {
            return;
        }
        Map<Long, List<Long>> userPaymentBillMap = new HashMap<>();
        for (FmsPaymentBillBase deletedOrder : deletedOrders) {
            String sourceBillIdStr = deletedOrder.getSourceBillId();
            String[] split = sourceBillIdStr.split(",");
            for (String s : split) {
                Long userId = applyBillCreateMap.get(Long.valueOf(s));
                if (userId == null) {
                    continue;
                }
                if (!userPaymentBillMap.containsKey(userId)) {
                    List<Long> list = new ArrayList<>();
                    list.add(deletedOrder.getBillId());
                    userPaymentBillMap.put(userId, list);
                } else {
                    List<Long> longs = userPaymentBillMap.get(userId);
                    longs.add(deletedOrder.getBillId());
                }
            }
        }

        Locale locale = UserLocaleContextHolder.getLocale();
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        Integer billTypeValue = BizSourceBillTypeEnum.PAYMENT_BILL.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        // 封装推送消息
        for (Map.Entry<Long, List<Long>> entry : userPaymentBillMap.entrySet()) {
            Long userId = entry.getKey();
            List<Long> orderIds = entry.getValue();
            List<FmsPaymentBillBase> messageOrders = deletedOrders.stream().filter(order -> orderIds.contains(order.getBillId())).toList();
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(),
                    billType, CollUtil.join(messageOrders.stream()
                    .map(FmsPaymentBillBase::getBillCode).toList(), StrPool.COMMA)};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.newArrayList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();

            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
//            messageOrders.forEach(order -> messageJumpParamVos.add(new MessageJumpParamVo(order.getBillId(),
//                    billTypeValue, order.getBillCode(), userId)));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(MessageKeyEnum.ORDER_DELETE_MSG, pushParam));
        }
    }
}

