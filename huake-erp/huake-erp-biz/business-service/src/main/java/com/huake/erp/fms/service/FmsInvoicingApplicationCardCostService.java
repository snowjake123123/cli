package com.huake.erp.fms.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationCardCostMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardCost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Service
@Slf4j
public class FmsInvoicingApplicationCardCostService
        extends ServiceImpl<FmsInvoicingApplicationCardCostMapper, FmsInvoicingApplicationCardCost> {

    public void deleteCardCostInfosByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardCost.class)
                .eq(FmsInvoicingApplicationCardCost::getApplicationId, applicationId));
    }

    public void deleteCardCostInfosByApplicationIds(List<Long> applicationIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardCost.class)
                .in(FmsInvoicingApplicationCardCost::getApplicationId, applicationIds));
    }

    public List<FmsInvoicingApplicationCardCost> getCostInfosByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationCardCost.class)
                .eq(FmsInvoicingApplicationCardCost::getApplicationId, applicationId));
    }
}