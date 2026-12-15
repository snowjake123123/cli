package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputInvoiceCardMapper;
import com.huake.erp.fms.entity.FmsInputInvoiceCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Service
@Slf4j
public class FmsInputInvoiceCardService extends ServiceImpl<FmsInputInvoiceCardMapper, FmsInputInvoiceCard> {

    /**
     * 根据源单卡片id查询开票明细卡片
     *
     * @param orderCardId 源单卡片id
     * @return 开票明细卡片列表
     */
    public List<FmsInputInvoiceCard> getInvoiceCardByCardId(Long orderCardId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                .eq(FmsInputInvoiceCard::getOrderCardId, orderCardId));
    }

    /**
     * 根据源单卡片id集合批量查询开票明细卡片
     *
     * @param orderCardIds 源单卡片id集合
     * @return 开票明细卡片列表
     */
    public List<FmsInputInvoiceCard> getInvoiceCardByCardIds(List<Long> orderCardIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCard>()
                .in(FmsInputInvoiceCard::getOrderCardId, orderCardIds));
    }
}
