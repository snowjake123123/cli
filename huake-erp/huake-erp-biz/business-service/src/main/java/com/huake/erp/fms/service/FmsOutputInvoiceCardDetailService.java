package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceCardDetailMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceCardDetail;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputInvoiceCardDetailService extends ServiceImpl<FmsOutputInvoiceCardDetailMapper,
        FmsOutputInvoiceCardDetail> {


    public List<FmsOutputInvoiceCardDetail> getInvoiceCardDetailByCardId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputInvoiceCardDetail.class).eq(FmsOutputInvoiceCardDetail::getOrderCardId, id));
    }

    public List<FmsOutputInvoiceCardDetail> getInvoiceCardDetailByInvoiceCardIds(List<Long> invoiceCardIds) {
        if (CollUtil.isEmpty(invoiceCardIds)) {
            return new ArrayList<>();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputInvoiceCardDetail.class).in(FmsOutputInvoiceCardDetail::getInvoiceCardId, invoiceCardIds));
    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputInvoiceCardDetail>().in(FmsOutputInvoiceCardDetail::getInvoiceCardId, delInvoiceIds));
    }

    public void batchRemoveByRelOrderCardIds(List<Long> deleteRelCardIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputInvoiceCardDetail>().in(FmsOutputInvoiceCardDetail::getOrderCardId, deleteRelCardIds));
    }

    public List<FmsOutputInvoiceCardDetail> getInvoiceCardDetailsByOrderId(Long orderId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceCardDetail>()
                .eq(FmsOutputInvoiceCardDetail::getSourceOrderId, orderId));
    }
}
