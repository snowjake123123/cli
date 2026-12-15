package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationInvoiceCardDetailMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCardDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Service
@Slf4j
public class FmsInvoicingApplicationInvoiceCardDetailService
        extends ServiceImpl<FmsInvoicingApplicationInvoiceCardDetailMapper, FmsInvoicingApplicationInvoiceCardDetail> {

    public void deleteInvoiceCardDetailInfosByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCardDetail.class)
                .eq(FmsInvoicingApplicationInvoiceCardDetail::getApplicationId, applicationId));
    }

    public void deleteInvoiceCardDetailInfosByApplicationIds(List<Long> applicationIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCardDetail.class)
                .in(FmsInvoicingApplicationInvoiceCardDetail::getApplicationId, applicationIds));
    }

    public List<FmsInvoicingApplicationInvoiceCardDetail> getRelationCardsByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationInvoiceCardDetail.class)
                .eq(FmsInvoicingApplicationInvoiceCardDetail::getApplicationId, applicationId));
    }
}