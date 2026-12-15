package com.huake.erp.business.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoiceOrderMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工厂发货单变更
 *
 * @author kimi
 * @since 2026-03-03
 **/
@Service
@Slf4j
public class BizFactoryInvoiceOrderChangeService extends ServiceImpl<BizFactoryInvoiceOrderMapper, BizFactoryInvoiceOrder> {
    @Resource
    private SaleChangeFulfillmentPrepareSagaHandler fulfillmentPrepare;
    @Resource
    private BizFactoryInvoiceOrderService bizFactoryInvoiceOrderService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 冻结订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds)
                .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单冻结
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizFactoryInvoiceOrder::getNoticeId,
                        receiptNoticeOrders.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList())
                .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 解冻订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds)
                .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单解除冻结
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizFactoryInvoiceOrder::getNoticeId,
                        receiptNoticeOrders.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList())
                .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 处理旧销售变更流程涉及的未完成工厂发货单，不修改已完成工厂发货单的历史数据。
     *
     * @param reqVo 销售差异
     * @param pushList 待提交成功后推送的消息
     * @param param 来源变更信息
     * @param affectedPurchaseIds 受影响的采购主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void saleChangeOrder(BizSaleChangeReqVo reqVo,
                                List<MessagePushParamVo> pushList,
                                BizOrderChangeParamVo param,
                                List<Long> affectedPurchaseIds) {
        if (CollUtil.isEmpty(CollUtil.intersectionDistinct(reqVo.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM))) {
            return;
        }
        // 拆单后变更按供货计划单维度下发：只处理本计划单下受影响的采购订单，不扫整个销售订单
        if (CollUtil.isEmpty(affectedPurchaseIds)) {
            return;
        }
        LambdaUpdateWrapper<BizFactoryInvoiceOrder> queryWrapper = new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, affectedPurchaseIds);
        List<BizFactoryInvoiceOrder> invoiceOrders = list(queryWrapper);
        if (CollUtil.isEmpty(invoiceOrders)) {
            return;
        }

        // 4. 处理执行中的：取消提交，改为未完成
        List<Long> pendingIds = invoiceOrders.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .filter(item -> !Objects.equals(item.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(BizFactoryInvoiceOrder::getNoticeId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            fulfillmentPrepare.cancelPending(pendingIds);
            update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                    .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .eq(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .in(BizFactoryInvoiceOrder::getNoticeId, pendingIds));
            invoiceOrders = invoiceOrders.stream().peek(r -> {
                if (pendingIds.contains(r.getNoticeId())) {
                    r.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                    r.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
                }
            }).toList();
        }
        List<BizFactoryInvoiceOrder> unCompletedOrders = invoiceOrders.stream()
                .filter(e -> Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        if (CollUtil.isNotEmpty(unCompletedOrders)) {
            List<Long> ids = unCompletedOrders.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList();
            bizFactoryInvoiceOrderService.delete(ids, false);
            buildMsgList(pushList, unCompletedOrders, MessageKeyEnum.ORDER_DELETE_MSG, param);
        }
    }

    /**
     * 采购变更仅处理未完成工厂单，对完成工厂单保留历史数量并发送变更通知。
     *
     * @param purchaseChangeReqVos 采购变更明细
     * @param pushList 待提交成功后推送的消息
     * @param param 来源变更信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void purchaseChangeOrder(List<BizPurchaseChangeReqVo> purchaseChangeReqVos,
                                    List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        // 1. 空值校验（基础空判断保留，避免 NPE）
        if (CollUtil.isEmpty(purchaseChangeReqVos)) {
            return;
        }
        Map<Long, BizPurchaseChangeReqVo> needChangeOrderMap = purchaseChangeReqVos.stream()
                .filter(p ->
                        CollUtil.isNotEmpty(CollUtil.intersectionDistinct(p.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM))
                                || p.getChangeTypes().contains(BizChangeTypeEnum.CHANGE_PD_PACKAGE.getType()))
                .collect(Collectors.toMap(BizPurchaseChangeReqVo::getPurchaseOrderId,
                        p -> p, (p1, p2) -> p2));
        if (CollUtil.isEmpty(needChangeOrderMap)) {
            return;
        }
        LambdaUpdateWrapper<BizFactoryInvoiceOrder> queryWrapper = new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, needChangeOrderMap.keySet());
        List<BizFactoryInvoiceOrder> invoiceOrders = list(queryWrapper);
        if (CollUtil.isEmpty(invoiceOrders)) {
            return;
        }

        // 4. 处理执行中的：取消提交，改为未完成
        List<Long> pendingIds = invoiceOrders.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .filter(item -> !Objects.equals(item.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(BizFactoryInvoiceOrder::getNoticeId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            fulfillmentPrepare.cancelPending(pendingIds);
            update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                    .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .eq(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .in(BizFactoryInvoiceOrder::getNoticeId, pendingIds));
            invoiceOrders = invoiceOrders.stream().peek(r -> {
                if (pendingIds.contains(r.getNoticeId())) {
                    r.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                    r.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
                }
            }).toList();
        }
        List<BizFactoryInvoiceOrder> unCompletedOrders = invoiceOrders.stream()
                .filter(e -> Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        if (CollUtil.isNotEmpty(unCompletedOrders)) {
            // 制单人不为空且非系统创建的发货单作废，制单人为空或系统创建的发货单删除
            List<Long> voidIds = unCompletedOrders.stream()
                    .filter(e -> Objects.nonNull(e.getPreparedBy())
                            && !CommonConstants.SYSTEM_BY.equals(e.getPreparedBy()))
                    .map(BizFactoryInvoiceOrder::getNoticeId).toList();
            if (CollUtil.isNotEmpty(voidIds)) {
                update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                        .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                        .in(BizFactoryInvoiceOrder::getNoticeId, voidIds));
            }
            List<BizFactoryInvoiceOrder> deleteOrders = unCompletedOrders.stream()
                    .filter(e -> Objects.isNull(e.getPreparedBy())
                            || CommonConstants.SYSTEM_BY.equals(e.getPreparedBy())).toList();
            if (CollUtil.isNotEmpty(deleteOrders)) {
                // 被删除的发货单均为无制单人/系统创建的单据，无可通知的制单人，不推送删除消息
                List<Long> ids = deleteOrders.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList();
                bizFactoryInvoiceOrderService.delete(ids, false);
            }
        }
    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              List<BizFactoryInvoiceOrder> invoiceOrders,
                              MessageKeyEnum messageKeyEnum, BizOrderChangeParamVo param) {
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer billTypeValue = BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        Map<Long, List<BizFactoryInvoiceOrder>> userOrderMap = invoiceOrders.stream()
                .collect(Collectors.groupingBy(BizFactoryInvoiceOrder::getPreparedBy));
        userOrderMap.forEach((userId, orders) -> {
            String joined = CollUtil.join(orders.stream().map(BizFactoryInvoiceOrder::getOrderCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(),
                    billType, joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            if (messageKeyEnum.getMsgKey().equals(MessageKeyEnum.ORDER_CHANGE_MSG.getMsgKey())) {
                orders.forEach(o -> messageJumpParamVos.add(new MessageJumpParamVo(o.getNoticeId(),
                        billTypeValue, o.getOrderCode(), o.getPreparedBy())));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));

        });
    }
}
