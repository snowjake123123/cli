package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.BizConsultProductPageVo;
import com.huake.erp.business.vo.resp.BizQuoteProductPageVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleOrderProductPageVo;
import com.huake.erp.business.vo.resp.BizSalePageExtVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageExtVo;
import com.huake.erp.business.vo.resp.SaleClassifyWithProductPageVo;
import com.huake.erp.business.vo.resp.SaleProductInfoPageVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.crm.service.CrmOrderRecordsService;
import com.huake.erp.crm.vo.req.CrmAfterSalesRecordReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordProductSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordSelVo;
import com.huake.erp.crm.vo.req.CrmOrderProductSelVo;
import com.huake.erp.crm.vo.req.CrmShipmentRecordReqVo;
import com.huake.erp.crm.vo.resp.CrmAfterSalesRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmShipmentRecordRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户单据记录控制层
 *
 * @author kimi
 * @since 2023-04-12
 **/
@RestController
@RequestMapping(ApiUrlConstant.CRM + "customer/orderRecords")
@Api(tags = "客户单据记录")
public class CrmOrderRecordsController {

    @Resource
    private CrmOrderRecordsService crmOrderRecordsService;

    /**
     * 售后记录
     *
     * @param reqVo 请求参数
     * @return 售后记录列表
     */
    @ApiOperation("售后记录")
    @PostMapping("/list/afterSales")
    public BaseResult<Page<CrmAfterSalesRecordRespVo>> listAfterSalesRecord(
            @RequestBody CrmAfterSalesRecordReqVo reqVo) {
        return crmOrderRecordsService.listAfterSalesRecord(reqVo);
    }

    /**
     * 出运记录
     *
     * @param reqVo 请求参数
     * @return 出运记录列表
     */
    @ApiOperation("出运记录")
    @PostMapping("/list/shipment")
    public BaseResult<Page<CrmShipmentRecordRespVo>> listShipmentRecord(@RequestBody CrmShipmentRecordReqVo reqVo) {
        return crmOrderRecordsService.listShipmentRecord(reqVo);
    }

    /**
     * 查询销售记录产品信息
     *
     * @return 查询结果
     */
    @ApiOperation("查询销售记录产品信息")
    @PostMapping("page/sale/product")
    public BaseResult<Page<BizSaleOrderProductPageVo>> getSaleProductList(@Validated @RequestBody
                                                                          CrmOrderProductSelVo selVo) {
        return BaseResult.ofSuccess(crmOrderRecordsService.getSaleProductList(selVo));
    }

    /**
     * 查询报价记录产品信息
     *
     * @return 查询结果
     */
    @ApiOperation("查询报价记录产品信息")
    @PostMapping("page/quote/product")
    public BaseResult<Page<BizSaleQuotationProduct>> getQuoteProductList(@Validated @RequestBody
                                                                         CrmOrderProductSelVo selVo) {
        return crmOrderRecordsService.getQuoteProductList(selVo);
    }

    /**
     * 查询询价记录产品信息
     *
     * @return 查询结果
     */
    @ApiOperation("查询询价记录产品信息")
    @PostMapping("page/consult/product")
    public BaseResult<Page<BizSaleInquiryProduct>> getConsultProductList(@Validated @RequestBody
                                                                         CrmOrderProductSelVo selVo) {
        return crmOrderRecordsService.getConsultProductList(selVo);
    }

    /**
     * 客户询价记录按订单
     *
     * @param recordSelVo 客户询价记录入参
     * @return 客户询价记录
     */
    @ApiOperation("客户询价记录按订单（旧）")
    @PostMapping("page/consultByOrder")
    public BaseResult<Page<BizSaleInquirySheetPageVO>> getConsultList(@Validated @RequestBody
                                                                      CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getConsultList(recordSelVo);
    }

    /**
     * 客户档案-销售询价记录(新)-按订单
     *
     * @param customerId  客户ID
     * @param recordSelVo 客户询价记录入参
     * @return 客户询价记录
     */
    @ApiOperation("客户档案-销售询价记录(新)-按订单")
    @PostMapping("page/getInquiryByOrder/{customerId}")
    public BaseResult<Page<InqSaleInquiryRecordVo>> getInquiryByOrder(@PathVariable Long customerId, @Validated @RequestBody InqSaleInquiryRecordReqVo recordSelVo) {
        return crmOrderRecordsService.getInquiryByOrder(customerId, recordSelVo);
    }

    /**
     * 客户档案-销售询价记录(新)-按产品
     *
     * @param recordSelVo 客户询价记录入参
     * @return 客户询价记录
     */
    @ApiOperation("客户档案-销售询价记录(新)-按产品")
    @PostMapping("page/getInquiryByPd/{customerId}")
    public BaseResult<Page<BizConsultProductPageVo>> getInquiryByPd(@PathVariable Long customerId, @Validated @RequestBody CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getInquiryByPd(customerId, recordSelVo);
    }

    /**
     * 客户销售记录
     *
     * @param recordSelVo 客户销售记录入参
     * @return 客户销售记录
     */
    @ApiOperation("客户销售记录按订单")
    @PostMapping("page/saleByOrder")
    public BaseResult<BizSalePageExtVo> getSaleList(@Validated @RequestBody CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getSaleList(recordSelVo);
    }

    /**
     * 客户销售记录（按产品）
     *
     * @param recordSelVo 客户销售记录入参
     * @return 客户销售记录（按产品）
     */
    @ApiOperation("客户销售记录（按产品）")
    @PostMapping("page/saleByProduct")
    public BaseResult<Page<SaleClassifyWithProductPageVo>> getSaleListClassifyWithProduct(
            @Validated @RequestBody CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getSaleListClassifyWithProduct(recordSelVo);
    }

    @ApiOperation("客户销售记录总金额（按产品）")
    @PostMapping("page/saleByProduct/totalAmount")
    public BaseResult<String> getSaleListClassifyTotalAmountWithProduct(
            @Validated @RequestBody CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getSaleListClassifyTotalAmountWithProduct(recordSelVo);
    }

    /**
     * 客户销售记录（按产品）
     *
     * @param productSelVo 客户销售记录入参
     * @return 客户销售记录（按产品）
     */
    @ApiOperation("客户销售记录（按产品）")
    @PostMapping("sale/product/info/page")
    public BaseResult<Page<SaleProductInfoPageVo>> getSaleProductInfoPage(
            @Validated @RequestBody CrmCustomerRecordProductSelVo productSelVo) {
        return crmOrderRecordsService.getSaleProductInfoPage(productSelVo);
    }

    /**
     * 客户报价记录
     *
     * @param recordSelVo 客户报价记录入参
     * @return 客户报价记录
     */
    @ApiOperation("客户报价记录按订单")
    @PostMapping("page/quoteByOrder")
    public BaseResult<BizSaleQuotationSheetPageExtVo> getQuoteList(@Validated @RequestBody CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getQuoteList(recordSelVo);
    }

    /**
     * 客户档案-客户询价记录按产品(旧)
     *
     * @param recordSelVo 客户询价记录入参
     * @return 客户询价记录
     */
    @ApiOperation("客户档案-客户询价记录按产品(旧)")
    @PostMapping("page/consultByPd")
    public BaseResult<Page<BizConsultProductPageVo>> getConsultListByPd(@Validated @RequestBody
                                                                        CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getConsultListByPd(recordSelVo);
    }

    /**
     * 客户报价记录按产品
     *
     * @param recordSelVo 客户报价记录入参
     * @return 客户报价记录
     */
    @ApiOperation("客户报价记录按产品")
    @PostMapping("page/quoteByPd")
    public BaseResult<Page<BizQuoteProductPageVo>> getQuoteListBypd(@Validated @RequestBody
                                                                    CrmCustomerRecordSelVo recordSelVo) {
        return crmOrderRecordsService.getQuoteListBypd(recordSelVo);
    }

}
