package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputInvoiceRelationOrderMapper;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelationOrderAmountResp;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubWriteOffSourceOrderVo;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 进项发票关联单据(FmsInputInvoiceRelationOrder)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Service
public class FmsInputInvoiceRelationOrderService extends ServiceImpl<FmsInputInvoiceRelationOrderMapper,
        FmsInputInvoiceRelationOrder> {


    /**
     * 获取关联单据的历史申请金额
     *
     * @param relationIds 关联单据id（暂时适用于采购订单）
     * @param orgId       租户id
     * @return
     */
    public List<FmsInputInvoiceRelationOrderAmountResp> selectHistoryOrderAmount(List<Long> relationIds, Long orgId) {
        return baseMapper.selectHistoryOrderAmount(relationIds, orgId);
    }

    public List<FmsInputInvoiceRelationOrder> getReceivedRelationOrder(Long relationOrderId) {
        return baseMapper.getReceivedRelationOrder(relationOrderId);
    }

    public List<FmsInputInvoiceRelationOrder> getAllRelationOrder(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsInputInvoiceRelationOrder.class)
                .eq(FmsInputInvoiceRelationOrder::getInvoiceId, invoiceId));
    }

    public List<FmsInvoiceStubWriteOffSourceOrderVo> querySourceOrderVo(List<Long> ids) {
        return baseMapper.querySourceOrderVo(ids);
    }
}
