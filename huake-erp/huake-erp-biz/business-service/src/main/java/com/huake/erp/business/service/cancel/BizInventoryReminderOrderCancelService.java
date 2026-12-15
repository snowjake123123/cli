package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizInventoryReminderOrderMapper;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 入库提醒单作废调整
 *
 * @author heyangyang
 * @since 2025-07-25
 */
@Slf4j
@Service
public class BizInventoryReminderOrderCancelService extends ServiceImpl<BizInventoryReminderOrderMapper, BizInventoryReminderOrder> {

    /**
     * 冻结订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        log.info("BizInventoryReminderOrderCancelService::freezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizInventoryReminderOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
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

    /**
     * 作废订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds) {
        log.info("BizInventoryReminderOrderCancelService::cancelOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizInventoryReminderOrder> entryBases = list(new LambdaQueryWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 入库提醒单作废
        update(new LambdaUpdateWrapper<BizInventoryReminderOrder>()
                .set(BizInventoryReminderOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
    }

    /**
     * 源单据关闭后的工厂发货单业务处理
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("BizInventoryReminderOrderCancelService::sourceCloseOrderCancel: {}", parentOrderIds);
        List<BizInventoryReminderOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizInventoryReminderOrder>()
                .in(BizInventoryReminderOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        List<BizInventoryReminderOrder> todoList = receiptNoticeOrders.stream().filter(e ->
                Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        if (CollUtil.isNotEmpty(todoList)) {
            //未完成的工厂发货单作废
            update(new LambdaUpdateWrapper<BizInventoryReminderOrder>()
                    .set(BizInventoryReminderOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .in(BizInventoryReminderOrder::getNoticeId, todoList.stream().map(BizInventoryReminderOrder::getNoticeId).collect(Collectors.toSet())));
        }
    }
}
