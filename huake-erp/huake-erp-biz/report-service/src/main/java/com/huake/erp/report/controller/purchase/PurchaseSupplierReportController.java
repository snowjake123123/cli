package com.huake.erp.report.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.purchase.PurchaseSupplierReportService;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierAnalysisTotalRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementReportParam;
import com.huake.erp.report.vo.resp.purchase.PurchaseSupplierProcurementRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierAfterSalesDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierInquiryKindRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOrderDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierOverviewRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierProductDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.SupplierSummaryRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 供货商分析报表
 *
 * @author kimi0614
 * @version 1.0
 * @since 2025-04-23
 */
@RestController
@Api(tags = "供货商分析报表")
@RequestMapping("report/purchase/supplier")
public class PurchaseSupplierReportController {

    @Resource
    private PurchaseSupplierReportService purchaseSupplierReportService;

    /**
     * 获取采购订单分析报表数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取供应商分析报表数据list")
    @PostMapping("/list")
    public BaseResult<Page<PurchaseSupplierProcurementRespVo>> list(
            @RequestBody PurchaseSupplierProcurementReportParam reqVo) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.list(reqVo));
    }

    /**
     * 供货商汇总列表（父级）
     *
     * @param param 查询参数
     * @return 供货商汇总分页数据
     */
    @ApiOperation("供货商汇总列表（父级）")
    @PostMapping("/summaryList")
    public BaseResult<Page<SupplierSummaryRespVo>> supplierSummaryList(
            @RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.supplierSummaryList(param));
    }

    /**
     * 供货商产品明细分页（子级）
     *
     * @param param 查询参数（包含supplierId）
     * @return 产品明细分页
     */
    @ApiOperation("供货商产品明细分页（子级）")
    @PostMapping("/productDetail")
    public BaseResult<Page<SupplierProductDetailRespVo>> supplierProductDetailList(
            @RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.supplierProductDetailList(param));
    }

    /**
     * 获取采购订单分析报表数据
     *
     * @param param 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取供应商分析报表-顶部统计数据")
    @PostMapping("/getSupplierAnalysisTotal")
    public BaseResult<PurchaseSupplierAnalysisTotalRespVo> getSupplierAnalysisTotal(
            @RequestBody PurchaseSupplierProcurementReportParam param) {
        return purchaseSupplierReportService.getSupplierAnalysisTotal(param);
    }

    /**
     * 查询原产品名称分页候选。
     *
     * @param param 原查询条件
     * @return 查询原产品名称分页候选结果
     */
    @ApiOperation("产品筛选查询")
    @PostMapping("/groupPdNameList")
    public BaseResult<Page<DownListVo>> groupPdNameList(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.groupPdNameList(param));
    }

    /**
     * 查询原供货商分页候选。
     *
     * @param param 原查询条件
     * @return 查询原供货商分页候选结果
     */
    @ApiOperation("供应商名称查询")
    @PostMapping("/groupSupplierList")
    public BaseResult<Page<DownListVo>> groupSupplierList(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.supplierList(param));
    }

    /**
     * 查询原产品名称漏斗。
     *
     * @param param 原查询条件
     * @return 查询原产品名称漏斗结果
     */
    @ApiOperation("漏斗-产品筛选查询")
    @PostMapping("/funnel/groupPdNameList")
    public BaseResult<List<DownListVo>> funnelGroupPdNameList(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.funnelGroupPdNameList(param));
    }

    /**
     * 查询原供货商漏斗。
     *
     * @param param 原查询条件
     * @return 查询原供货商漏斗结果
     */
    @ApiOperation("漏斗-供应商名称查询")
    @PostMapping("/funnel/groupSupplierList")
    public BaseResult<List<DownListVo>> funnelSupplierList(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.funnelSupplierList(param));
    }

    /**
     * 查询原产品型号分页候选。
     *
     * @param param 原查询条件
     * @return 查询原产品型号分页候选结果
     */
    @ApiOperation("产品型号查询")
    @PostMapping("/groupPdModelList")
    public BaseResult<Page<DownListVo>> groupPdModelList(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.groupPdModelList(param));
    }

    /**
     * 供货商分析报 趋势分析
     *
     * @param param 查询参数
     * @return 下部数据
     */
    @ApiOperation("供货商分析报-趋势分析 ")
    @PostMapping("/getSupplierAnalysisList")
    public BaseResult<List<PurchaseSupplierAnalysisRespVo>> getSupplierAnalysisList(
            @RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.getSupplierAnalysisList(param));
    }

    @ApiOperation("采购总额最高的供货商")
    @GetMapping("/defaultSupplier")
    public BaseResult<PurchaseSupplierProcurementRespVo> getDefaultSupplier() {
        return BaseResult.ofSuccess(purchaseSupplierReportService.getDefaultSupplier());
    }

    /**
     * 查询供货商统计概览，沿用报表日期和数据范围。
     *
     * @param param 必须指定单个供货商的查询条件
     * @return 供货商统计概览
     */
    @ApiOperation("供货商统计概览")
    @PostMapping("/overview")
    public BaseResult<SupplierOverviewRespVo> overview(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.overview(param));
    }

    /**
     * 查询采购订单分页明细，沿用报表日期和数据范围。
     *
     * @param param 必须指定单个供货商的查询条件
     * @return 采购订单分页明细
     */
    @ApiOperation("采购订单分页明细")
    @PostMapping("/orderDetail")
    public BaseResult<Page<SupplierOrderDetailRespVo>> orderDetail(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.orderDetail(param));
    }

    /**
     * 查询询价产品行分页明细，沿用报表日期和数据范围。
     *
     * @param param 必须指定单个供货商的查询条件
     * @return 询价产品行分页明细
     */
    @ApiOperation("询价产品行分页明细")
    @PostMapping("/inquiryDetail")
    public BaseResult<Page<SupplierInquiryDetailRespVo>> inquiryDetail(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.inquiryDetail(param));
    }

    /**
     * 查询询价产品种类分页明细，沿用报表日期和数据范围。
     *
     * @param param 必须指定单个供货商的查询条件
     * @return 询价产品种类分页明细
     */
    @ApiOperation("询价产品种类分页明细")
    @PostMapping("/inquiryProductDetail")
    public BaseResult<Page<SupplierInquiryKindRespVo>> inquiryProductDetail(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.inquiryProductDetail(param));
    }

    /**
     * 查询售后SKU产品行分页明细，沿用报表日期和数据范围。
     *
     * @param param 必须指定单个供货商的查询条件
     * @return 售后SKU产品行分页明细
     */
    @ApiOperation("售后SKU产品行分页明细")
    @PostMapping("/afterSalesDetail")
    public BaseResult<Page<SupplierAfterSalesDetailRespVo>> afterSalesDetail(@RequestBody PurchaseSupplierProcurementReportParam param) {
        return BaseResult.ofSuccess(purchaseSupplierReportService.afterSalesDetail(param));
    }

}
