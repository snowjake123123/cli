package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import com.huake.erp.fms.service.FmsInvoiceNotificationRelCardService;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 描述：开票通知单作废 服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 **/
@Service
@Slf4j
public class FmsInvoiceNotificationCancelService extends ServiceImpl<FmsInvoiceNotificationMapper, FmsInvoiceNotification> {
    @Resource
    private FmsInvoiceNotificationRelCardService relCardService;

    /**
     * 开票通知单冻结
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> purchaseOrderIds) {
        // 根据关联订单查询开票通知单，冻结开票通知单
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        log.info("FmsInvoiceNotificationCancelService::updateInvoiceNotificationFreeze...");
        // 查询关联的开票通知单
        List<FmsInvoiceNotificationRelCard> sourceOrderIds = relCardService.getListBySourceOrderIds(purchaseOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        Set<Long> invoiceNotificationIds = sourceOrderIds.stream().map(FmsInvoiceNotificationRelCard::getInvoiceId).collect(Collectors.toSet());
        List<FmsInvoiceNotification> invoiceNotifications = baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceNotification>().in(FmsInvoiceNotification::getInvoiceId, invoiceNotificationIds));
        if (CollUtil.isEmpty(invoiceNotifications)) {
            return;
        }
        // 计算冻结次数并修改冻结状态
        // 冻结进项发票
        invoiceNotifications.forEach(fmsInputInvoice -> {
            Integer freezeFrequency = fmsInputInvoice.getFreezeFrequency();
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            fmsInputInvoice.setFreezeFrequency(atomicInteger.incrementAndGet());
            fmsInputInvoice.setOrderFreezeStatus(Boolean.TRUE);
        });
        updateBatchById(invoiceNotifications);
    }


    /**
     * 开票通知单解冻
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateInvoiceNotificationCancelFreeze(Set<Long> purchaseOrderIds) {
        log.info("FmsInvoiceNotificationCancelService::updateInvoiceNotificationCancelFreeze...");
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        // 查询关联的开票通知单
        List<FmsInvoiceNotificationRelCard> sourceOrderIds = relCardService.getListBySourceOrderIds(purchaseOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        Set<Long> invoiceNotificationIds = sourceOrderIds.stream().map(FmsInvoiceNotificationRelCard::getInvoiceId).collect(Collectors.toSet());
        List<FmsInvoiceNotification> invoiceNotifications = baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceNotification>().in(FmsInvoiceNotification::getInvoiceId, invoiceNotificationIds));
        if (CollUtil.isEmpty(invoiceNotifications)) {
            return;
        }

        for (FmsInvoiceNotification invoiceNotification : invoiceNotifications) {
            Integer freezeFrequency = invoiceNotification.getFreezeFrequency();
            if (freezeFrequency == 1) {
                invoiceNotification.setOrderFreezeStatus(Boolean.FALSE);
            }
            AtomicInteger atomicInteger = new AtomicInteger(freezeFrequency);
            invoiceNotification.setFreezeFrequency(atomicInteger.decrementAndGet());
        }
        updateBatchById(invoiceNotifications);

    }

    /**
     * 开票通知单作废
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateInvoiceNotificationCancel(Set<Long> purchaseOrderIds, BizOrderOperateTypeEnum operateType) {
        // 单据作废，标记相关的关联信息
        // 单据关闭 无需处理
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        log.info("FmsInvoiceNotificationCancelService::updateInvoiceNotificationCancel...");
        // 查询命中源采购订单的关联单据
        List<FmsInvoiceNotificationRelCard> relationOrders = relCardService.getListBySourceOrderIds(purchaseOrderIds);
        if (CollUtil.isEmpty(relationOrders)) {
            return;
        }
        if (operateType.equals(BizOrderOperateTypeEnum.CANCEL)) {
            relCardService.updateIsCancelBySourceOrderIds(purchaseOrderIds, BizOrderIsCancelEnum.CANCEL.getValue());
        }
        if (operateType.equals(BizOrderOperateTypeEnum.CLOSED)) {
            relCardService.updateIsCancelBySourceOrderIds(purchaseOrderIds, BizOrderIsCancelEnum.CLOSE.getValue());
        }
    }
}
