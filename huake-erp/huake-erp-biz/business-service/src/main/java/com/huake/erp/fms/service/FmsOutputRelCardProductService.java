package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputRelCardProductMapper;
import com.huake.erp.fms.entity.FmsOutputRelCardProduct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputRelCardProductService extends ServiceImpl<FmsOutputRelCardProductMapper,
        FmsOutputRelCardProduct> {


    public List<FmsOutputRelCardProduct> getProductByCardId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelCardProduct.class).eq(FmsOutputRelCardProduct::getOrderCardId, id));
    }

    public List<FmsOutputRelCardProduct> getProductByCardIds(List<Long> cardIds) {
        if (CollUtil.isEmpty(cardIds)) {
            return new ArrayList<>();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputRelCardProduct.class).in(FmsOutputRelCardProduct::getOrderCardId, cardIds));

    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsOutputRelCardProduct.class).in(FmsOutputRelCardProduct::getOutputInvoiceId, delInvoiceIds));
    }

    public void batchRemoveByRelOrderCardIds(List<Long> deleteProductCostRelCardIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsOutputRelCardProduct.class).in(FmsOutputRelCardProduct::getOrderCardId, deleteProductCostRelCardIds));
    }
}
