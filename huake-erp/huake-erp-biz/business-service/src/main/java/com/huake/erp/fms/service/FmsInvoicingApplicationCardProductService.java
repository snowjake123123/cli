package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationCardProductMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardProduct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Service
@Slf4j
public class FmsInvoicingApplicationCardProductService
        extends ServiceImpl<FmsInvoicingApplicationCardProductMapper, FmsInvoicingApplicationCardProduct> {

    public void deleteCardProductInfosByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardProduct.class)
                .eq(FmsInvoicingApplicationCardProduct::getApplicationId, applicationId));
    }

    public void deleteCardProductInfosByApplicationIds(List<Long> applicationIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardProduct.class)
                .in(FmsInvoicingApplicationCardProduct::getApplicationId, applicationIds));
    }

    public List<FmsInvoicingApplicationCardProduct> getProductInfosByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardProduct.class)
                .eq(FmsInvoicingApplicationCardProduct::getApplicationId, applicationId));
    }
}