package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceRelationOrderCostMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 销项发票关联单据费用信息(FmsOutputInvoiceRelationOrderCost)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Service
@Deprecated
public class FmsOutputInvoiceRelationOrderCostService extends ServiceImpl<FmsOutputInvoiceRelationOrderCostMapper,
        FmsOutputInvoiceRelationOrderCost> {


    /**
     * 根据id查询销项发票已绑定的费用信息
     *
     * @param invoiceId 销项发票id
     * @return 销项发票关联单据费用信息列表
     */
    public List<FmsOutputInvoiceRelationOrderCost> getOutputCostsByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource,
                        BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue())
                .eq(FmsOutputInvoiceRelationOrderCost::getRelation, Boolean.TRUE));
    }

    /**
     * 查询销项发票所有的费用信息
     *
     * @param invoiceId 销项发票id
     * @return 销项发票关联单据所有费用信息列表
     */
    public List<FmsOutputInvoiceRelationOrderCost> getOutputAllCostsBySourceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource,
                        BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue()));
    }


    /**
     * 根据id查询进项发票已绑定的费用信息
     *
     * @param invoiceId 进项发票id
     * @return 进项发票关联单据费用信息列表
     */
    public List<FmsOutputInvoiceRelationOrderCost> getInputCostsByInvoiceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource, BizSourceBillTypeEnum.INPUT_INVOICE.getValue())
                .eq(FmsOutputInvoiceRelationOrderCost::getRelation, Boolean.TRUE));
    }

    public List<FmsOutputInvoiceRelationOrderCost> forWriteOffByInvoiceIdAndRelationOrderIds(Long invoiceId, List<Long> relationOrderIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .in(FmsOutputInvoiceRelationOrderCost::getOrderId, relationOrderIds)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource, BizSourceBillTypeEnum.INPUT_INVOICE.getValue()));
    }


    /**
     * 根据id查询进项发票未绑定的费用信息
     *
     * @param invoiceId 进项发票id
     * @return 根据id查询进项发票未绑定的费用信息
     */
    public List<FmsOutputInvoiceRelationOrderCost> getInputUnusedCostsBySourceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource, BizSourceBillTypeEnum.INPUT_INVOICE.getValue())
                .eq(FmsOutputInvoiceRelationOrderCost::getRelation, Boolean.FALSE));
    }

    /**
     * 查询进项发票所有的费用信息
     *
     * @param invoiceId 进项发票id
     * @return 进项发票关联单据所有费用信息列表
     */
    public List<FmsOutputInvoiceRelationOrderCost> getInputAllCostsBySourceId(Long invoiceId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsOutputInvoiceRelationOrderCost>()
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceId, invoiceId)
                .eq(FmsOutputInvoiceRelationOrderCost::getInvoiceSource,
                        BizSourceBillTypeEnum.INPUT_INVOICE.getValue()));
    }

    public void physicalDelCosts(Long invoiceId, Integer invoiceType) {
        baseMapper.physicalDelCosts(invoiceId, invoiceType);
    }
}
