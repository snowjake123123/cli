package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoiceNotificationCardDetailMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCardDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 开票通知单-开票明细行(FmsInvoiceNotificationCardDetail)表服务实现类
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Service
@Slf4j
public class FmsInvoiceNotificationCardDetailService
        extends ServiceImpl<FmsInvoiceNotificationCardDetailMapper, FmsInvoiceNotificationCardDetail> {

    public List<FmsInvoiceNotificationCardDetail> getListByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationCardDetail.class)
                .eq(FmsInvoiceNotificationCardDetail::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceNotificationCardDetail> getListByInvoiceIds(List<Long> invoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationCardDetail.class)
                .in(FmsInvoiceNotificationCardDetail::getInvoiceId, invoiceIds));
    }

    public List<FmsInvoiceNotificationCardDetail> getListByCardId(Long invoiceCardId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoiceNotificationCardDetail.class)
                .eq(FmsInvoiceNotificationCardDetail::getInvoiceCardId, invoiceCardId));
    }

    public void deleteByInvoiceId(Long invoiceId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationCardDetail.class)
                .eq(FmsInvoiceNotificationCardDetail::getInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> invoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoiceNotificationCardDetail.class)
                .in(FmsInvoiceNotificationCardDetail::getInvoiceId, invoiceIds));
    }
}
