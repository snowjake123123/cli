package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationInvoiceCardMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Service
@Slf4j
public class FmsInvoicingApplicationInvoiceCardService
        extends ServiceImpl<FmsInvoicingApplicationInvoiceCardMapper, FmsInvoicingApplicationInvoiceCard> {

    public void deleteInvoiceCardInfosByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCard.class)
                .eq(FmsInvoicingApplicationInvoiceCard::getApplicationId, applicationId));
    }

    public void deleteInvoiceCardInfosByApplicationIds(List<Long> applicationIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCard.class)
                .in(FmsInvoicingApplicationInvoiceCard::getApplicationId, applicationIds));
    }

    public List<FmsInvoicingApplicationInvoiceCard> getRelationCardsByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCard.class)
                .eq(FmsInvoicingApplicationInvoiceCard::getApplicationId, applicationId));
    }
}
