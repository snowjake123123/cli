package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationRelCardMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 开票通知单-开票内容块(FmsInvoiceNotificationRelCard)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Service
@Slf4j
public class FmsInvoiceNotificationRelCardService
        extends ServiceImpl<FmsInvoiceNotificationRelCardMapper, FmsInvoiceNotificationRelCard> {

    public List<FmsInvoiceNotificationRelCard> getListByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCard.class)
                .eq(FmsInvoiceNotificationRelCard::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceNotificationRelCard> getListByInvoiceIds(Collection<Long> invoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCard.class)
                .in(FmsInvoiceNotificationRelCard::getInvoiceId, invoiceIds));
    }

    public List<FmsInvoiceNotificationRelCard> getListBySourceOrderIds(Set<Long> sourceOrderIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCard.class)
                .in(FmsInvoiceNotificationRelCard::getSourceOrderId, sourceOrderIds));
    }

    public void deleteByInvoiceId(Long invoiceId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCard.class)
                .eq(FmsInvoiceNotificationRelCard::getInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> invoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCard.class)
                .in(FmsInvoiceNotificationRelCard::getInvoiceId, invoiceIds));
    }

    public void updateIsCancelBySourceOrderIds(Set<Long> sourceOrderIds, Integer isCancel) {
        baseMapper.update(new LambdaUpdateWrapper<>(FmsInvoiceNotificationRelCard.class)
                .set(FmsInvoiceNotificationRelCard::getIsCancel, isCancel)
                .in(FmsInvoiceNotificationRelCard::getSourceOrderId, sourceOrderIds));
    }
}
