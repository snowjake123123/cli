package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputRelApplyMapper;
import com.huake.erp.fms.entity.FmsOutputRelApply;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputRelApplyService extends ServiceImpl<FmsOutputRelApplyMapper,
        FmsOutputRelApply> {


    public List<FmsOutputRelApply> getRelApplyByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelApply.class).eq(FmsOutputRelApply::getOutputInvoiceId, invoiceId));
    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsOutputRelApply.class).in(FmsOutputRelApply::getOutputInvoiceId, delInvoiceIds));
    }

    public Map<Long, List<FmsOutputRelApply>> getRelApplyByInvoiceIds(List<Long> invoiceIds) {
        List<FmsOutputRelApply> fmsOutputRelApplies = baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelApply.class).in(FmsOutputRelApply::getOutputInvoiceId, invoiceIds));
        return fmsOutputRelApplies.stream().collect(Collectors.groupingBy(FmsOutputRelApply::getOutputInvoiceId));
    }

    public List<FmsOutputRelApply> getRelApplyByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelApply.class).eq(FmsOutputRelApply::getInvoicingApplicationId, applicationId));
    }

    public void deleteByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsOutputRelApply.class).eq(FmsOutputRelApply::getInvoicingApplicationId, applicationId));
    }
}
