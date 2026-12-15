package com.huake.erp.report.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.report.vo.req.purchase.PurchaseOrderAnalysisReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderTypeDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderAnalysisReportRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderAnalysisReportTotalRespVO;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderTrendAnalysisRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.purchase.PurchaseOrderAnalysisReportService;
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
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@RestController
@Api(tags = "采购订单分析报表")
@RequestMapping(ApiUrlConstant.REPORT + "purchase/analysis")
public class PurchaseOrderAnalysisReportController {

    @Resource
    private PurchaseOrderAnalysisReportService purchaseOrderAnalysisReportService;

    /**
     * 获取采购订单分析报表总计数据
     *
     * @param reqVo 查询参数
     * @return 总计数据
     */
    @ApiOperation("获取采购订单分析报表总计数据")
    @PostMapping("/total")
    public BaseResult<PurchaseOrderAnalysisReportTotalRespVO> getPurchaseOrderAnalysisReportTotal(
            @RequestBody PurchaseOrderAnalysisReportReqVo reqVo) {
        return purchaseOrderAnalysisReportService.getPurchaseOrderAnalysisReportTotal(reqVo);
    }

    /**
     * 获取采购订单分析报表数据
     *
     * @param reqVo 查询参数
     * @return 上部数据
     */
    @ApiOperation("获取采购订单分析报表数据")
    @PostMapping("/top")
    public BaseResult<PurchaseOrderAnalysisReportRespVo> getPurchaseOrderAnalysisReportTop(
            @RequestBody PurchaseOrderAnalysisReportReqVo reqVo) {
        return purchaseOrderAnalysisReportService.getPurchaseOrderAnalysisReportTop(reqVo);
    }

    /**
     * 订单类型明细
     *
     * @param reqVo 查询参数
     * @return 中部数据
     */
    @ApiOperation("订单类型明细")
    @PostMapping("/middle")
    public BaseResult<Page<PurchaseAnalysisOrderTypeDetailRespVo>> getPurchaseOrderAnalysisReportMiddle(
            @RequestBody PurchaseOrderAnalysisReportReqVo reqVo) {
        return purchaseOrderAnalysisReportService.getPurchaseOrderAnalysisReportMiddle(reqVo);
    }

    @ApiOperation("漏斗-制单人")
    @PostMapping("/funnel/createBy")
    public BaseResult<List<DownListVo>> funnelCreateBy(@RequestBody PurchaseOrderAnalysisReportReqVo reqVo) {
        return purchaseOrderAnalysisReportService.funnelCreateBy(reqVo);
    }

    @ApiOperation("漏斗-所属部门")
    @PostMapping("/funnel/dept")
    public BaseResult<List<DownListVo>> funnelDept() {
        return purchaseOrderAnalysisReportService.funnelDept();
    }

    /**
     * 订单趋势分析
     *
     * @param reqVo 查询参数
     * @return 下部数据
     */
    @ApiOperation("订单趋势分析")
    @PostMapping("/bottom")
    public BaseResult<List<PurchaseOrderTrendAnalysisRespVo>> getPurchaseOrderAnalysisReportBottom(
            @RequestBody PurchaseOrderAnalysisReportReqVo reqVo) {
        return purchaseOrderAnalysisReportService.getPurchaseOrderAnalysisReportBottom(reqVo);
    }

}
