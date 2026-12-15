package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrderProductNumResp;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrderProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销项发票关联单据产品信息(FmsOutputInvoiceRelationOrderProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Mapper
public interface FmsOutputInvoiceRelationOrderProductMapper extends BaseMapper<FmsOutputInvoiceRelationOrderProduct> {

    void physicalDelProducts(@Param("invoiceId") Long invoiceId,
                             @Param("invoiceType") Integer invoiceType);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderProduct> getAllProducts();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsOutputInvoiceRelationOrderProductResp> getAllProductsAmdSaleOrderId();

    @InterceptorIgnore(tenantLine = "true")
    void updateProductSnapshot(@Param("products") List<FmsOutputInvoiceRelationOrderProduct> products);

    @InterceptorIgnore(tenantLine = "true")
    void updateProductSpuAndSkuSnapshot(@Param("products") List<FmsOutputInvoiceRelationOrderProduct> products);

    List<FmsOutputInvoiceRelationOrderProduct> getOutputProductsByInvoiceId(@Param("invoiceId") Long invoiceId,
                                                                            @Param("invoiceSource") Integer invoiceSource);

    List<FmsOutputInvoiceRelationOrderProduct> getOutputAllProductsBySourceId(@Param("invoiceId") Long invoiceId,
                                                                              @Param("invoiceSource") Integer invoiceSource);

    List<FmsOutputInvoiceRelationOrderProduct> getInputProductsByInvoiceId(@Param("invoiceId") Long invoiceId,
                                                                           @Param("invoiceSource") Integer invoiceSource);

    List<FmsOutputInvoiceRelationOrderProduct> getInputAllProductsBySourceId(@Param("invoiceId") Long invoiceId,
                                                                             @Param("invoiceSource") Integer invoiceSource);

    /**
     * 根据采购订单获取已开票的产品数量
     *
     * @param purchaseIds 采购订单ids
     * @return
     */
    List<FmsOutputInvoiceRelationOrderProductNumResp> selectPdHistoryProductNum(@Param("purchaseIds") List<Long> purchaseIds);
}
