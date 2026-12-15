package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationCardMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 开票通知单-开票明细卡片(FmsInvoiceNotificationCard)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Service
@Slf4j
public class FmsInvoiceNotificationCardService
        extends ServiceImpl<FmsInvoiceNotificationCardMapper, FmsInvoiceNotificationCard> {

    public List<FmsInvoiceNotificationCard> getListByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationCard.class)
                .eq(FmsInvoiceNotificationCard::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceNotificationCard> getListByInvoiceIds(List<Long> invoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationCard.class)
                .in(FmsInvoiceNotificationCard::getInvoiceId, invoiceIds));
    }

    public void deleteByInvoiceId(Long invoiceId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationCard.class)
                .eq(FmsInvoiceNotificationCard::getInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> invoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationCard.class)
                .in(FmsInvoiceNotificationCard::getInvoiceId, invoiceIds));
    }
}
