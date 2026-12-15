package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.fms.dao.FmsInvoiceNotificationMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import com.huake.erp.fms.service.FmsInvoiceNotificationRelCardService;
import com.huake.erp.fms.service.FmsInvoiceNotificationService;
import com.huake.erp.i18n.convert.I18nConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 描述：开票通知单变更 服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 **/
@Service
@Slf4j
public class FmsInvoiceNotificationChangeService extends ServiceImpl<FmsInvoiceNotificationMapper, FmsInvoiceNotification> {
    @Resource
    private FmsInvoiceNotificationRelCardService relCardService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FmsInvoiceNotificationService invoiceNotificationService;

    /**
     * 开票通知单冻结
     *
     * @param purchaseOrderIds 采购订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> purchaseOrderIds) {
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        // 更新开票通知单冻结中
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
    public void unFreezeOrder(Set<Long> purchaseOrderIds) {
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return;
        }
        // 更新开票通知单解冻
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
     * 开票通知单处理
     *
     * @param purchaseChangeReqVos 采购订单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeOrder(List<BizPurchaseChangeReqVo> purchaseChangeReqVos) {
        // 关联卡片 记录单据变更即可，保存时校验：{原单编号}已变更，请一出后重新保存
        if (CollUtil.isEmpty(purchaseChangeReqVos)) {
            return;
        }
        // 获取变更的采购订单id集合
        List<Long> changeOrderAmountOrderIds = purchaseChangeReqVos.stream()
                .map(BizPurchaseChangeReqVo::getPurchaseOrderId).toList();
        if (CollUtil.isEmpty(changeOrderAmountOrderIds)) {
            return;
        }
        // 获取变更的采购订单关联的开票通知单
        List<FmsInvoiceNotificationRelCard> relationOrders =
                relCardService.getListBySourceOrderIds(new HashSet<>(changeOrderAmountOrderIds));
        if (CollUtil.isEmpty(relationOrders)) {
            return;
        }
        // 记录开票通知单 关联卡片订单已变更
        for (FmsInvoiceNotificationRelCard relationOrder : relationOrders) {
            relationOrder.setIsSourceChanged(1);
        }
        relCardService.updateBatchById(relationOrders);
    }

    public void revokeOrder(Set<Long> purchaseIds) {
        // 产品口径：上游单据撤回不影响已生成的开票通知单，不做标记
        // 关联卡片 记录单据变更即可，保存时校验：{原单编号}已变更，请一出后重新保存
        // if (CollUtil.isEmpty(purchaseIds)) {
        //     return;
        // }
        // // 获取变更的采购订单关联的开票通知单
        // List<FmsInvoiceNotificationRelCard> relationOrders =
        //         relCardService.getListBySourceOrderIds(new HashSet<>(purchaseIds));
        // if (CollUtil.isEmpty(relationOrders)) {
        //     return;
        // }
        // // 记录开票通知单 关联卡片订单已变更
        // for (FmsInvoiceNotificationRelCard relationOrder : relationOrders) {
        //     relationOrder.setIsSourceRevoke(1);
        // }
        // relCardService.updateBatchById(relationOrders);
    }
}
