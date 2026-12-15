package com.huake.erp.business.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizInventoryReminderOrderMapper;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizInventoryReminderProductService;
import com.huake.erp.business.service.BizInventoryReminderRecipientService;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
public class BizInventoryReminderOrderChangeService extends ServiceImpl<BizInventoryReminderOrderMapper, BizInventoryReminderOrder> {
    @Resource
    private BizInventoryReminderProductService reminderProductService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizInventoryReminderRecipientService reminderRecipientService;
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
        List<BizInventoryReminderOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds)
                .ne(BizInventoryReminderOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单冻结
        update(new LambdaUpdateWrapper<BizInventoryReminderOrder>()
                .set(BizInventoryReminderOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
    }

    /**
     * 解冻订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        log.info("BizInventoryReminderOrderCancelService::unFreezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizInventoryReminderOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单解除冻结
        update(new LambdaUpdateWrapper<BizInventoryReminderOrder>()
                .set(BizInventoryReminderOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeOrder(List<BizPurchaseChangeReqVo> purchaseChangeReqVos, List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        // 1. 空值校验（基础空判断保留，避免 NPE）
        if (CollUtil.isEmpty(purchaseChangeReqVos)) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer billTypeValue = BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
        Map<Long, BizPurchaseChangeReqVo> needChangeOrderMap = purchaseChangeReqVos.stream()
                .filter(p ->
                        CollUtil.isNotEmpty(CollUtil.intersectionDistinct(p.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM)))
                .collect(Collectors.toMap(BizPurchaseChangeReqVo::getPurchaseOrderId,
                        p -> p, (p1, p2) -> p2));
        if (CollUtil.isEmpty(needChangeOrderMap)) {
            return;
        }
        LambdaUpdateWrapper<BizInventoryReminderOrder> queryWrapper = new LambdaUpdateWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, needChangeOrderMap.keySet());
        List<BizInventoryReminderOrder> invoiceOrders = list(queryWrapper);
        if (CollUtil.isEmpty(invoiceOrders)) {
            return;
        }
        List<Long> ids = invoiceOrders.stream().map(BizInventoryReminderOrder::getNoticeId).toList();
        LambdaQueryWrapper<BizInventoryReminderProduct> pdWrapper = new LambdaQueryWrapper<BizInventoryReminderProduct>()
                .in(BizInventoryReminderProduct::getNoticeId, ids);
        reminderProductService.remove(pdWrapper);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET.getValue());
        wmsOrderTraceService.delete(ids);
        reminderRecipientService.delRecipient(ids);
        removeByIds(ids);
        buildMsgList(pushList, invoiceOrders, MessageKeyEnum.ORDER_DELETE_MSG, billType, billTypeValue, param, changeSourceBillType);
    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              List<BizInventoryReminderOrder> reminderOrders,
                              MessageKeyEnum messageKeyEnum, String billType,
                              Integer billTypeValue, BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        Map<Long, List<BizInventoryReminderOrder>> userOrderMap = reminderOrders.stream()
                .collect(Collectors.groupingBy(BizInventoryReminderOrder::getPreparedBy));
        userOrderMap.forEach((userId, orders) -> {
            String joined = CollUtil.join(orders.stream().map(BizInventoryReminderOrder::getOrderCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(), billType, joined};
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
