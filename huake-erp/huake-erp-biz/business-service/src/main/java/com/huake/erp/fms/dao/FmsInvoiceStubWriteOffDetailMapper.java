package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceInvoiceStubVo;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubFlatDTO;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发票存根核销明细表(FmsInvoiceStubWriteOffDetail)数据库访问层
 *
 * @author kimi
 * @since 2026-06-11
 */
@Mapper
public interface FmsInvoiceStubWriteOffDetailMapper extends BaseMapper<FmsInvoiceStubWriteOffDetail> {

    /**
     * 根据存根ID查询核销明细列表
     *
     * @param invoiceStubId 存根ID
     * @return 核销明细列表
     */
    List<FmsInvoiceStubWriteOffDetail> listByStubId(@Param("invoiceStubId") Long invoiceStubId,
                                                    @Param("status") Integer status);

    /**
     * 根据存根ID批量删除核销明细
     *
     * @param invoiceStubIds 存根ID列表
     * @return 影响行数
     */
    int deleteByStubIds(@Param("invoiceStubIds") List<Long> invoiceStubIds);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatchAllColumn(@Param("writeOffDetailsToSave") List<FmsInvoiceStubWriteOffDetail> writeOffDetailsToSave);

    List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubBySaleOrderId(@Param("invoiceId") Long invoiceId,
                                                                    @Param("invoiceOrderType") Integer invoiceOrderType,
                                                                    @Param("saleOrderId") Long saleOrderId,
                                                                    @Param("saleOrderType") Integer saleOrderType,
                                                                    @Param("source") Integer source);

    List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubForSaleTrace(@Param("invoiceOrderType") Integer invoiceOrderType,
                                                                    @Param("saleOrderId") Long saleOrderId,
                                                                    @Param("saleOrderType") Integer saleOrderType);

    List<FmsOutputInvoiceStubFlatDTO> getRelInvoiceStubForEdit(@Param("pairList") List<FmsOutputInvoice> fmsOutputInvoices,
                                                               @Param("invoiceOrderType") Integer sourceInvoiceOrderType,
                                                               @Param("orgId") Long orgId);

    List<FmsOutputInvoiceStubFlatDTO> getRelInvoiceStubForEditForInput(@Param("pairList") List<FmsInputInvoice> fmsInputInvoices,
                                                                       @Param("invoiceOrderType") Integer sourceInvoiceOrderType,
                                                                       @Param("orgId") Long orgId);

    /**
     * 采购订单跟踪-查询进项发票核销关联的发票存根（按存根聚合，核销人/核销时间取最近一次）
     *
     * @param purchaseIds     采购订单id列表
     * @param sourceInvoiceType 源发票类型：1进项发票
     * @param orderType       源单类型：3采购订单
     * @param orgId           组织id
     * @return 发票存根列表
     */
    List<BizPurchaseTraceInvoiceStubVo> getRelInvoiceStubForPurchaseTrace(@Param("purchaseIds") List<Long> purchaseIds,
                                                                          @Param("sourceInvoiceType") Integer sourceInvoiceType,
                                                                          @Param("orderType") Integer orderType,
                                                                          @Param("orgId") Long orgId);

}
