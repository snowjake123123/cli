package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationRelCardProductMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardProduct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 开票通知单-卡片产品(FmsInvoiceNotificationRelCardProduct)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Service
@Slf4j
public class FmsInvoiceNotificationRelCardProductService
        extends ServiceImpl<FmsInvoiceNotificationRelCardProductMapper, FmsInvoiceNotificationRelCardProduct> {

    public List<FmsInvoiceNotificationRelCardProduct> getListByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardProduct.class)
                .eq(FmsInvoiceNotificationRelCardProduct::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceNotificationRelCardProduct> getListByInvoiceIds(List<Long> invoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardProduct.class)
                .in(FmsInvoiceNotificationRelCardProduct::getInvoiceId, invoiceIds));
    }

    public void deleteByInvoiceId(Long invoiceId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardProduct.class)
                .eq(FmsInvoiceNotificationRelCardProduct::getInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> invoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationRelCardProduct.class)
                .in(FmsInvoiceNotificationRelCardProduct::getInvoiceId, invoiceIds));
    }
}
