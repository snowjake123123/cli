package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputRelCardMapper;
import com.huake.erp.fms.entity.FmsInputRelCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Service
@Slf4j
public class FmsInputRelCardService extends ServiceImpl<FmsInputRelCardMapper, FmsInputRelCard> {

    /**
     * 根据进项发票id查询源单卡片
     *
     * @param inputInvoiceId 进项发票id
     * @return 源单卡片列表
     */
    public List<FmsInputRelCard> getCardByInvoiceId(Long inputInvoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCard>()
                .eq(FmsInputRelCard::getInputInvoiceId, inputInvoiceId));
    }

    /**
     * 根据进项发票id集合批量查询源单卡片
     *
     * @param inputInvoiceIds 进项发票id集合
     * @return 源单卡片列表
     */
    public List<FmsInputRelCard> getCardByInvoiceIds(List<Long> inputInvoiceIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCard>()
                .in(FmsInputRelCard::getInputInvoiceId, inputInvoiceIds));
    }
}
