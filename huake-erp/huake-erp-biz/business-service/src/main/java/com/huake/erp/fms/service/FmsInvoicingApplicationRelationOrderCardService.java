package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationRelationOrderCardMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Service
@Slf4j
public class FmsInvoicingApplicationRelationOrderCardService
        extends ServiceImpl<FmsInvoicingApplicationRelationOrderCardMapper, FmsInvoicingApplicationRelationOrderCard> {

    public List<FmsInvoicingApplicationRelationOrderCard> getFmsInvoicingOrderCardByApplication(List<Long> applicationIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .in(FmsInvoicingApplicationRelationOrderCard::getApplicationId, applicationIds));
    }

    public void deleteCardInfosByApplicationId(Long applicationId) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .eq(FmsInvoicingApplicationRelationOrderCard::getApplicationId, applicationId));
    }

    public void deleteCardInfosByApplicationIds(List<Long> applicationIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .in(FmsInvoicingApplicationRelationOrderCard::getApplicationId, applicationIds));
    }

    public List<FmsInvoicingApplicationRelationOrderCard> getRelationCardsByApplicationId(Long applicationId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class).eq(FmsInvoicingApplicationRelationOrderCard::getApplicationId, applicationId));
    }

    public List<FmsInvoicingApplicationRelationOrderCard> getCardInfosBySourceBillId(Long saleId, Integer sourceOrderType) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId, saleId)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderType, sourceOrderType));
    }

    public List<FmsInvoicingApplicationRelationOrderCard> getCardInfosBySourceBillIds(Set<Long> saleIds, Integer sourceOrderType) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .in(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId, saleIds)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderType, sourceOrderType));
    }


    public void cancelRelationOrderCard(Long saleId, Integer sourceOrderType, Integer value) {
        baseMapper.update(new LambdaUpdateWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .set(FmsInvoicingApplicationRelationOrderCard::getIsCancel, value)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId, saleId)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderType, sourceOrderType));
    }

    public void changeRelationOrderCard(Long saleId, Integer sourceOrderType) {
        baseMapper.update(new LambdaUpdateWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .set(FmsInvoicingApplicationRelationOrderCard::getIsSourceChanged, 1)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId, saleId)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderType, sourceOrderType));
    }

    public void revokeRelationOrderCard(Long saleId, Integer sourceOrderType) {
        baseMapper.update(new LambdaUpdateWrapper<>(FmsInvoicingApplicationRelationOrderCard.class)
                .set(FmsInvoicingApplicationRelationOrderCard::getIsSourceRevoke, 1)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId, saleId)
                .eq(FmsInvoicingApplicationRelationOrderCard::getSourceOrderType, sourceOrderType));
    }
}