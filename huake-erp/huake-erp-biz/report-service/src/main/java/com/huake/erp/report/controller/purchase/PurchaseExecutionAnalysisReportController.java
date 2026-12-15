package com.huake.erp.report.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.purchase.PurchaseExecutionAnalysisReportService;
import com.huake.erp.report.vo.req.purchase.PurchaseExecutionAnalysisReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseExecutionAnalysisTotalRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryPercentRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 采购订单分析报表
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-07
 */
@RestController
@Api(tags = "采购订单执行分析报表")
@RequestMapping(ApiUrlConstant.REPORT + "purchase/execution")
public class PurchaseExecutionAnalysisReportController {

    @Resource
    private PurchaseExecutionAnalysisReportService purchaseExecutionAnalysisReportService;

    /**
     * 获取采购订单分析报表数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取顶部统计数据")
    @PostMapping("/total")
    public BaseResult<PurchaseExecutionAnalysisTotalRespVo> getPurchaseOrderAnalysisReportTotal(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseOrderAnalysisReportTotal(reqVo);
    }

    /**
     * 获取产品分类占比数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取产品分类占比数据")
    @PostMapping("category/percent")
    public BaseResult<List<PurchasePdCategoryPercentRespVo>> getPurchaseAnalysisReportCategoryPercent(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportCategoryPercent(reqVo);
    }

    /**
     * 获取订单状态占比数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取订单状态占比数据")
    @PostMapping("order/percent")
    public BaseResult<List<PurchaseOrderStatusPercentRespRespVo>> getPurchaseAnalysisReportOrderPercent(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportOrderPercent(reqVo);
    }

    /**
     * 获取订单状态占比数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取订单状态占比数据")
    @PostMapping("pay/percent")
    public BaseResult<List<PurchasePayStatusPercentRespRespVo>> getPurchaseAnalysisReportPayPercent(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportPayPercent(reqVo);
    }

    /**
     * 获取采购订单分析报表数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取产品分类详情数据")
    @PostMapping("category/detail")
    public BaseResult<Page<PurchasePdCategoryDetailRespVo>> getPurchaseAnalysisReportCategoryDetail(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportCategoryDetail(reqVo);
    }

    /**
     * 获取订单状态详情数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取订单状态详情数据")
    @PostMapping("order/detail")
    public BaseResult<Page<PurchaseOrderStatusDetailRespRespVo>> getPurchaseAnalysisReportOrderDetail(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportOrderDetail(reqVo);
    }

    /**
     * 获取付款状态详情数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取付款状态详情数据")
    @PostMapping("pay/detail")
    public BaseResult<Page<PurchasePayStatusDetailRespRespVo>> getPurchaseAnalysisReportPayDetail(
            @RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.getPurchaseAnalysisReportPayDetail(reqVo);
    }

    @ApiOperation("漏斗-制单人")
    @PostMapping("/funnel/createBy")
    public BaseResult<List<DownListVo>> funnelCreateBy(@RequestBody PurchaseExecutionAnalysisReportReqVo reqVo) {
        return purchaseExecutionAnalysisReportService.funnelCreateBy(reqVo);
    }

    @ApiOperation("漏斗-所属部门")
    @PostMapping("/funnel/dept")
    public BaseResult<List<DownListVo>> funnelDept() {
        return purchaseExecutionAnalysisReportService.funnelDept();
    }

}
