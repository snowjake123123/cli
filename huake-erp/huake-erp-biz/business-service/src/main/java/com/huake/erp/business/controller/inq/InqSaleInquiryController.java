package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.service.inq.InqInquiryMessageCountService;
import com.huake.erp.business.service.inq.InqPurInquiryQuotationLadderService;
import com.huake.erp.business.service.inq.InqPurInquiryQuotationPackageService;
import com.huake.erp.business.service.inq.InqQuotationHistoryService;
import com.huake.erp.business.service.inq.InqSaleInquiryService;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecommendVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryUpsertVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryVo;
import com.huake.erp.business.vo.resp.BizGenerateSaleQuotationVo;
import com.huake.erp.business.vo.resp.inq.BizGenerateDomesticOrderVo;
import com.huake.erp.business.vo.resp.inq.BizGenerateExportOrderVo;
import com.huake.erp.business.vo.resp.inq.InqPdPackageRespVo;
import com.huake.erp.business.vo.resp.inq.InqQuotationHistoryRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPageRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleQuotationProductOptionRespVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPriceVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售询价表 服务类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/sale")
@Api(tags = "销售询价单控制层(新)")
public class InqSaleInquiryController {

    @Resource
    private InqSaleInquiryService inqSaleInquiryService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;

    @ApiOperation("销售询价单列表分页信息获取")
    @PostMapping("page")
    public BaseResult<Page<InqSaleInquiryPageRespVo>> page(@RequestBody InqSaleInquiryPageReqVo reqVo) {
        return inqSaleInquiryService.page(reqVo);
    }

    @ApiOperation("销售询价单信息保存")
    @PostMapping("save")
    @SysLog(logType = LogEnumType.INSERT, value = "销售询价单信息保存")
    public BaseResult<Long> save(@Validated @RequestBody InqSaleInquiryUpsertVo reqVo) {
        return inqSaleInquiryService.insert(reqVo);
    }

    @ApiOperation("销售询价单编辑")
    @PostMapping("edit")
    @SysLog(logType = LogEnumType.UPDATE, value = "销售询价单信息编辑")
    public BaseResult<?> edit(@Validated @RequestBody InqSaleInquiryUpsertVo reqVo) {
        return inqSaleInquiryService.edit(reqVo);
    }


    @ApiOperation("销售询价单询价")
    @PostMapping("inquiry")
    @SysLog(logType = LogEnumType.UPDATE, value = "销售询价单信息整单询价")
    public BaseResult<Long> inquiry(@RequestBody InqSaleInquiryVo inquiryVo) {
        return inqSaleInquiryService.inquiry(inquiryVo);
    }

    @ApiOperation("销售询价单推荐产品询价")
    @PostMapping("inquiry/recommend")
    @SysLog(logType = LogEnumType.UPDATE, value = "销售询价单推荐产品询价")
    public BaseResult<Long> inquiryRecommend(@RequestBody InqSaleInquiryRecommendVo recommendVo) {
        return inqSaleInquiryService.inquiryRecommend(recommendVo);
    }

    @ApiOperation("销售询价单生成下游产品选择")
    @PostMapping("/generate/product/option/{inquiryId}")
    public BaseResult<List<InqSaleQuotationProductOptionRespVo>> generateProductOption(@PathVariable("inquiryId") Long inquiryId) {
        return inqSaleInquiryService.generateProductOption(inquiryId);
    }

    @ApiOperation("获取销售询价单报价产品信息")
    @PostMapping("/quotation/product/info/{inquiryId}")
    public BaseResult<List<InqSaleQuotationProductOptionRespVo>> getQuotationProductInfo(@PathVariable("inquiryId") Long inquiryId,
                                                                                         @RequestParam(value = "createTimeSort", required = false) String createTimeSort) {
        return inqSaleInquiryService.getProductInfo(inquiryId, createTimeSort);
    }

    @ApiOperation("销售询价单生成报价单（组装数据）")
    @PostMapping("/generate/sale/quotation/{inquiryId}")
    public BaseResult<BizGenerateSaleQuotationVo> generationSaleQuotation(@PathVariable("inquiryId") Long inquiryId, @RequestBody List<BizSaleInquiryProduct> inquiryProducts) {
        return inqSaleInquiryService.generationSaleQuotation(inquiryId, inquiryProducts);
    }

    @ApiOperation("销售询价单生成出口订单（组装数据）")
    @PostMapping("/generate/sale/export/{inquiryId}")
    public BaseResult<BizGenerateExportOrderVo> generationSaleExport(@PathVariable("inquiryId") Long inquiryId, @RequestBody List<BizSaleInquiryProduct> inquiryProducts) {
        return inqSaleInquiryService.generationSaleExport(inquiryId, inquiryProducts);
    }

    @ApiOperation("销售询价单生成内销订单（组装数据）")
    @PostMapping("/generate/sale/domestic/{inquiryId}")
    public BaseResult<BizGenerateDomesticOrderVo> generationSaleDomestic(@PathVariable("inquiryId") Long inquiryId, @RequestBody List<BizSaleInquiryProduct> inquiryProducts) {
        return inqSaleInquiryService.generationSaleDomestic(inquiryId, inquiryProducts);
    }

    @ApiOperation("产品历史价查询")
    @PostMapping("spu/historical")
    public BaseResult<InquiryProductHistoricalPriceVo> queryHistoricalPrice(@RequestBody BizProductHistoricalPriceReqVo reqVo) {
        return inqSaleInquiryService.queryHistoricalPrice(reqVo);
    }

    @ApiOperation("产品历史价-制单人漏斗")
    @PostMapping("spu/historical/funnel/user")
    public BaseResult<Page<SysUserListVo>> funnelHistoricalPrepared(@RequestBody BizProductHistoricalPriceReqVo reqVo) {
        return inqSaleInquiryService.funnelHistoricalPrepared(reqVo);
    }

    @GetMapping("/ladder/{skuPdId}")
    @ApiOperation("(9月份询价新)销售询价单-报价行关联sku的产品档案阶梯价查询(pd_price_sku)")
    public BaseResult<List<PdPriceSku>> ladder(@PathVariable("skuPdId") Long skuPdId) {
        return BaseResult.ofSuccess(inqPurInquiryQuotationLadderService.listLadderBySkuPdId(skuPdId));
    }

    @GetMapping("/package/{quotationId}/{skuPdId}")
    @ApiOperation("(9月份询价新)销售询价单-报价行关联sku的产品档案包装信息查询(pd_package)")
    public BaseResult<List<InqPdPackageRespVo>> packageList(@PathVariable("quotationId") Long quotationId, @PathVariable("skuPdId") Long skuPdId) {
        return BaseResult.ofSuccess(inqPurInquiryQuotationPackageService.listPackageByQuotationIdSkuPdId(quotationId, skuPdId));
    }

    @GetMapping("/history/{quotationId}")
    @ApiOperation("销售询价单历史报价查询（不包含最新一条）")
    public BaseResult<List<InqQuotationHistoryRespVo>> history(@PathVariable("quotationId") Long quotationId) {
        return inqQuotationHistoryService.querySaleHistoryList(quotationId);
    }

    @ApiOperation("基础信息详情获取")
    @GetMapping("detail/bool/{inqSaleInquiryId}")
    public BaseResult<Boolean> getInqSaleInquiryDetailBool(@PathVariable("inqSaleInquiryId") Long inqSaleInquiryId) {
        return inqSaleInquiryService.getInqSaleInquiryDetailBool(inqSaleInquiryId);
    }

    @ApiOperation("基础信息详情获取")
    @GetMapping("detail/{inqSaleInquiryId}")
    public BaseResult<InqSaleInquiryRespVo> getInqSaleInquiryDetail(@PathVariable("inqSaleInquiryId") Long inqSaleInquiryId) {
        return inqSaleInquiryService.getInqSaleInquiryDetail(inqSaleInquiryId);
    }

    @GetMapping("/unReadMessage/clear/{id}")
    @ApiOperation("销售询价单-未读消息清空")
    public BaseResult<InqPurInquirySheet> unreadMessageClear(@PathVariable("id") Long id) {
        return inqInquiryMessageCountService.unreadMessageClear(id);
    }

    @ApiOperation("批量删除销售询价单")
    @PostMapping("delete/batch/check")
    @SysLog(logType = LogEnumType.DEL, value = "批量删除销售询价单")
    public BaseResult<Boolean> deleteBatchCheck(@RequestBody List<Long> inquiryIdList) {
        return inqSaleInquiryService.deleteBatchCheck(inquiryIdList);
    }

    @ApiOperation("批量删除销售询价单")
    @PostMapping("delete/batch")
    @SysLog(logType = LogEnumType.DEL, value = "批量删除销售询价单")
    public BaseResult<Long> deleteBatch(@RequestBody List<Long> inquiryIdList) {
        return inqSaleInquiryService.deleteBatch(inquiryIdList);
    }
}
