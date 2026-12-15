package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.BizConsultProductPageVo;
import com.huake.erp.business.vo.resp.BizQuoteProductPageVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleOrderProductPageVo;
import com.huake.erp.business.vo.resp.BizSalePageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.business.vo.resp.SaleClassifyWithProductPageVo;
import com.huake.erp.business.vo.resp.SaleProductInfoPageVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.crm.vo.req.CrmAfterSalesRecordReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordProductSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordSelVo;
import com.huake.erp.crm.vo.req.CrmShipmentRecordReqVo;
import com.huake.erp.crm.vo.resp.CrmAfterSalesRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmShipmentRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 客户单据记录数据访问层
 *
 * @author kimi
 * @since 2023-04-12
 **/
@Mapper
public interface CrmOrderRecordsMapper {
    /**
     * 查询询价记录
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 查询结果
     */
    Page<BizSaleInquirySheetPageVO> getConsultList(Page<BizSaleInquirySheetPageVO> page,
                                                   @Param("selVo") CrmCustomerRecordSelVo selVo);


    /**
     * 客户档案-销售询价记录(新)-按订单
     *
     * @param page        分页模型
     * @param recordSelVo 查询参数
     * @return 查询结果
     */
    Page<InqSaleInquiryRecordVo> getInquiryByOrder(Page<InqSaleInquiryRecordVo> page, @Param("reqVo") InqSaleInquiryRecordReqVo recordSelVo);

    /**
     * 客户档案-销售询价记录(新)-按产品
     *
     * @param page        分页模型
     * @param recordSelVo 查询参数
     * @return 查询结果
     */
    Page<BizConsultProductPageVo> getInquiryByPd(Page<BizConsultProductPageVo> page, @Param("selVo") CrmCustomerRecordSelVo recordSelVo);


    /**
     * 查询销售记录
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 查询结果
     */
    Page<BizSalePageVo> getSaleOrderList(Page<BizSalePageVo> page, @Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 查询销售记录本位币总额
     *
     * @param selVo 查询参数
     * @return 本位币总额
     */
    BigDecimal getSaleOrderTotalBaseCurrencyAmount(@Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 查询报价记录
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 查询结果
     */
    Page<BizSaleQuotationSheetPageVo> getQuoteList(Page<BizSaleQuotationSheetPageVo> page,
                                                   @Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 查询内销订单产品信息
     *
     * @param orderId    订单id
     * @param objectPage f分页对象
     * @return 查询结果
     */
    Page<BizSaleOrderProductPageVo> getProductByDomesticOrderId(@Param("orderId") Long orderId,
                                                                Page<BizSaleOrderProductPageVo> objectPage);

    /**
     * 查询出口订单产品信息
     *
     * @param orderId    订单id
     * @param objectPage 分页对象
     * @return 查询结果
     */
    Page<BizSaleOrderProductPageVo> getProductByExportOrderId(@Param("orderId") Long orderId,
                                                              Page<BizSaleOrderProductPageVo> objectPage);

    /**
     * 查询电商订单产品信息
     *
     * @param orderId    订单id
     * @param objectPage 分页对象
     * @return 查询结果
     */
    Page<BizSaleOrderProductPageVo> getProductByEcommerceOrderId(@Param("orderId") Long orderId,
                                                                 Page<BizSaleOrderProductPageVo> objectPage);
Page<BizSaleOrderProductPageVo> getProductByAfterSalesOrderId(@Param("orderId") Long orderId,
                                                                 Page<BizSaleOrderProductPageVo> objectPage);

    /**
     * 客户销售记录（按产品）
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 客户销售记录（按产品）
     */
    Page<SaleClassifyWithProductPageVo> getSaleListClassifyWithProduct(Page<BizConsultProductPageVo> page,
                                                                       @Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 查询指定客户下符合条件的成交产品金额总和
     * @param selVo 筛选条件（customerId必填，startTime/endTime/keyword非必填）
     * @return 金额总和
     */
    BigDecimal getSaleListClassifyTotalAmountWithProduct(@Param("selVo") CrmCustomerRecordSelVo selVo);


    /**
     * 客户销售记录 (购买过的产品分页信息)
     *
     * @param page        分页模型
     * @param recordSelVo 查询参数
     * @return 查询结果
     */
    Page<SaleProductInfoPageVo> getSaleProductInfoPage(@Param("page") Page<SaleProductInfoPageVo> page,
                                                       @Param("selVo") CrmCustomerRecordProductSelVo recordSelVo);

    /**
     * 查询报价产品信息
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 查询结果
     */
    Page<BizConsultProductPageVo> getConsultListBypd(Page<BizConsultProductPageVo> page,
                                                     @Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 查询询价产品信息
     *
     * @param page  分页模型
     * @param selVo 查询参数
     * @return 查询结果
     */
    Page<BizQuoteProductPageVo> getQuoteListByPd(Page<BizQuoteProductPageVo> page,
                                                 @Param("selVo") CrmCustomerRecordSelVo selVo);

    /**
     * 出运记录
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 出运记录列表
     */
    Page<CrmShipmentRecordRespVo> listShipmentRecord(Page<CrmShipmentRecordRespVo> page,
                                                     @Param("reqVo") CrmShipmentRecordReqVo reqVo);

    /**
     * 售后记录
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 售后记录列表
     */
    Page<CrmAfterSalesRecordRespVo> listAfterSalesRecord(Page<CrmAfterSalesRecordRespVo> page,
                                                         @Param("reqVo") CrmAfterSalesRecordReqVo reqVo);

    /**
     * 获取本位币总额
     *
     * @param customerId 客户id
     * @return 本位币总额
     */
    BigDecimal getTotalBaseCurrencyAmount(@Param("customerId") Long customerId);

}
