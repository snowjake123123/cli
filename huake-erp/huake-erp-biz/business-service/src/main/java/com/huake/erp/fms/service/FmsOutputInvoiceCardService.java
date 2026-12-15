package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceCardMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceCard;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * @author jiangzc
 * @since 2026-08-10
 */

@Service
public class FmsOutputInvoiceCardService extends ServiceImpl<FmsOutputInvoiceCardMapper,
        FmsOutputInvoiceCard> {


    public List<FmsOutputInvoiceCard> getInvoiceCardByCardId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceCard>().eq(FmsOutputInvoiceCard::getOrderCardId, id));
    }

    public List<FmsOutputInvoiceCard> getInvoiceCardByCardIds(List<Long> cardIds) {
        if (CollUtil.isEmpty(cardIds)) {
            return new ArrayList<>();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceCard>().in(FmsOutputInvoiceCard::getOrderCardId, cardIds));
    }

    public void deleteByInvoiceIds(List<Long> delInvoiceIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputInvoiceCard>().in(FmsOutputInvoiceCard::getOutputInvoiceId, delInvoiceIds));
    }

    public void batchRemoveByRelOrderCardIds(List<Long> deleteRelCardIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsOutputInvoiceCard>().in(FmsOutputInvoiceCard::getOrderCardId, deleteRelCardIds));
    }
}
