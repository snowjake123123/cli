package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceRelationOrderProductMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrderProductNumResp;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrderProductResp;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 销项发票关联单据产品信息(FmsOutputInvoiceRelationOrderProduct)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-15
 */

@Service
@Deprecated
public class FmsOutputInvoiceRelationOrderProductService extends ServiceImpl<FmsOutputInvoiceRelationOrderProductMapper,
        FmsOutputInvoiceRelationOrderProduct> {


    /**
     * 根据id查询销项发票已绑定的产品信息
     *
     * @param invoiceId 销项发票id
     * @return 销项发票关联单据产品信息列表
     */
    public List<FmsOutputInvoiceRelationOrderProduct> getOutputProductsByInvoiceId(Long invoiceId) {
        return baseMapper.getOutputProductsByInvoiceId(invoiceId, BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue());
    }

    /**
     * 查询销项发票所有相关的产品信息
     *
     * @param invoiceId 销项发票id
     * @return 销项发票关联单据产品信息列表
     */
    public List<FmsOutputInvoiceRelationOrderProduct> getOutputAllProductsBySourceId(Long invoiceId) {
        return baseMapper.getOutputAllProductsBySourceId(invoiceId, BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue());
    }

    /**
     * 根据id查询进项发票已绑定的产品信息
     *
     * @param invoiceId 进项发票id
     * @return 进项发票关联单据产品信息列表
     */
    public List<FmsOutputInvoiceRelationOrderProduct> getInputProductsByInvoiceId(Long invoiceId) {
        return baseMapper.getInputProductsByInvoiceId(invoiceId, BizSourceBillTypeEnum.INPUT_INVOICE.getValue());
    }

    public List<FmsOutputInvoiceRelationOrderProduct> getInputProductsForWriteOffByInvoiceIdAndRelationOrderIds(Long invoiceId, List<Long> relationOrderIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOutputInvoiceRelationOrderProduct.class)
                .eq(FmsOutputInvoiceRelationOrderProduct::getInvoiceId, invoiceId)
                .in(FmsOutputInvoiceRelationOrderProduct::getOrderId, relationOrderIds)
                .eq(FmsOutputInvoiceRelationOrderProduct::getInvoiceSource, BizSourceBillTypeEnum.INPUT_INVOICE.getValue()));
    }

    /**
     * 查询进项发票未使用的产品信息
     *
     * @param invoiceId 进项发票id
     * @return 进项发票关联单据产品信息列表
     */
    public List<FmsOutputInvoiceRelationOrderProduct> getInputAllProductsBySourceId(Long invoiceId) {
        return baseMapper.getInputAllProductsBySourceId(invoiceId, BizSourceBillTypeEnum.INPUT_INVOICE.getValue());
    }

    public List<FmsOutputInvoiceRelationOrderProduct> getAllProducts() {
        return baseMapper.getAllProducts();
    }

    public List<FmsOutputInvoiceRelationOrderProductResp> getAllProductsAmdSaleOrderId() {
        return baseMapper.getAllProductsAmdSaleOrderId();
    }

    public void physicalDelProducts(Long invoiceId, Integer invoiceType) {
        baseMapper.physicalDelProducts(invoiceId, invoiceType);
    }

    public List<FmsOutputInvoiceRelationOrderProductNumResp> getPdHistoryProductNum(List<Long> purchaseIds) {
        return baseMapper.selectPdHistoryProductNum(purchaseIds);
    }
}
