package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputRelCardMapper;
import com.huake.erp.fms.entity.FmsOutputRelCard;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputRelCardService extends ServiceImpl<FmsOutputRelCardMapper,
        FmsOutputRelCard> {


    public List<FmsOutputRelCard> getCardByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelCard.class).eq(FmsOutputRelCard::getOutputInvoiceId, invoiceId));
    }

    public List<FmsOutputRelCard> getCardByInvoiceIds(List<Long> invoiceIdList) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelCard.class).in(FmsOutputRelCard::getOutputInvoiceId, invoiceIdList));
    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsOutputRelCard.class).in(FmsOutputRelCard::getOutputInvoiceId, delInvoiceIds));
    }
}
