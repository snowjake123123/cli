package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationRelCardCostMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardCost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 开票通知单-卡片费用(FmsInvoiceNotificationRelCardCost)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Service
@Slf4j
public class FmsInvoiceNotificationRelCardCostService
        extends ServiceImpl<FmsInvoiceNotificationRelCardCostMapper, FmsInvoiceNotificationRelCardCost> {

    public List<FmsInvoiceNotificationRelCardCost> getListByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardCost.class)
                .eq(FmsInvoiceNotificationRelCardCost::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceNotificationRelCardCost> getListByInvoiceIds(List<Long> invoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardCost.class)
                .in(FmsInvoiceNotificationRelCardCost::getInvoiceId, invoiceIds));
    }

    public void deleteByInvoiceId(Long invoiceId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardCost.class)
                .eq(FmsInvoiceNotificationRelCardCost::getInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> invoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardCost.class)
                .in(FmsInvoiceNotificationRelCardCost::getInvoiceId, invoiceIds));
    }
}
