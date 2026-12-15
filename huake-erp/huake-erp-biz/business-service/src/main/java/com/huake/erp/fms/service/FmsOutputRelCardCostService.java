package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputRelCardCostMapper;
import com.huake.erp.fms.entity.FmsOutputRelCardCost;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputRelCardCostService extends ServiceImpl<FmsOutputRelCardCostMapper,
        FmsOutputRelCardCost> {


    public List<FmsOutputRelCardCost> getCostByCardId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputRelCardCost>().eq(FmsOutputRelCardCost::getOrderCardId, id));
    }

    public List<FmsOutputRelCardCost> getCostByCardIds(List<Long> cardIds) {
        if (CollUtil.isEmpty(cardIds)) {
            return new ArrayList<>();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputRelCardCost>().in(FmsOutputRelCardCost::getOrderCardId, cardIds));
    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputRelCardCost>().in(FmsOutputRelCardCost::getOutputInvoiceId, delInvoiceIds));
    }

    public void batchRemoveByRelOrderCardIds(List<Long> deleteProductCostRelCardIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputRelCardCost>().in(FmsOutputRelCardCost::getOrderCardId, deleteProductCostRelCardIds));
    }
}
