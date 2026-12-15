package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputInvoiceCardDetailMapper;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Service
@Slf4j
public class FmsInputInvoiceCardDetailService extends ServiceImpl<FmsInputInvoiceCardDetailMapper, FmsInputInvoiceCardDetail> {

    /**
     * 根据源单卡片id查询开票明细行
     *
     * @param orderCardId 源单卡片id
     * @return 开票明细行列表
     */
    public List<FmsInputInvoiceCardDetail> getInvoiceCardDetailByCardId(Long orderCardId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                .eq(FmsInputInvoiceCardDetail::getOrderCardId, orderCardId));
    }

    /**
     * 根据开票明细卡片id集合批量查询开票明细行
     *
     * @param invoiceCardIds 开票明细卡片id集合
     * @return 开票明细行列表
     */
    public List<FmsInputInvoiceCardDetail> getInvoiceCardDetailByInvoiceCardIds(List<Long> invoiceCardIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                .in(FmsInputInvoiceCardDetail::getInvoiceCardId, invoiceCardIds));
    }

    public List<FmsInputInvoiceCardDetail> getInvoiceCardDetailByRelOrderId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                .eq(FmsInputInvoiceCardDetail::getSourceOrderId, id));
    }

    /**
     * 根据进项发票主表id查询开票明细行
     *
     * @param inputInvoiceId 进项发票主表id
     * @return 开票明细行列表
     */
    public List<FmsInputInvoiceCardDetail> getInvoiceCardDetailByInputInvoiceId(Long inputInvoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputInvoiceCardDetail>()
                .eq(FmsInputInvoiceCardDetail::getSourceOrderId, inputInvoiceId));
    }
}
