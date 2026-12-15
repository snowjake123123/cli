package com.huake.erp.report.controller;

import com.huake.erp.business.vo.req.BizExportOrderStatisticReqVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticAmountBottomRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticProductMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticReceiveMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticStatusMiddleRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderStatisticTopRespVo;
import com.huake.erp.business.vo.resp.report.BizTimeAxisRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.BizOrderStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 出口订单报表
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@RestController
@Api(tags = "出口内销订单分析表")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.BIZ)
public class BizExportOrderStatisticController {

    @Resource
    private BizOrderStatisticService bizOrderStatisticService;

    /**
     * 出口订单分析表时间轴获取
     *
     * @param reqVo 请求参数
     * @return 时间轴获取
     */
    @ApiOperation("出口订单分析表时间轴获取")
    @PostMapping("/export/order/analysis/time_axis")
    public BaseResult<BizTimeAxisRespVo> exportOrderStatisticTimeAxis(@RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticTimeAxis(reqVo);
    }

    /**
     * 内销订单分析表时间轴获取
     *
     * @param reqVo 请求参数
     * @return 时间轴获取
     */
    @ApiOperation("内销订单分析表时间轴获取")
    @PostMapping("/domestic/order/analysis/time_axis")
    public BaseResult<BizTimeAxisRespVo> domesticOrderStatisticTimeAxis(@RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticTimeAxis(reqVo);
    }

    /**
     * 顶部数据合集
     *
     * @param reqVo 请求参数
     * @return 顶部数据合集
     */
    @ApiOperation("出口订单顶部数据合集")
    @PostMapping("/export/order/analysis/top")
    public BaseResult<BizOrderStatisticTopRespVo> exportOrderStatisticAnalysisTop(@RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticAnalysisTop(reqVo);
    }

    /**
     * 顶部数据合集
     *
     * @param reqVo 请求参数
     * @return 顶部数据合集
     */
    @ApiOperation("内销订单顶部数据合集")
    @PostMapping("/domestic/order/analysis/top")
    public BaseResult<BizOrderStatisticTopRespVo> domesticOrderStatisticAnalysisTop(@RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticAnalysisTop(reqVo);
    }

    /**
     * 出口订单分析表状态总金额
     */
    @ApiOperation("出口订单分析表状态总金额")
    @PostMapping("/export/order/analysis/status")
    public BaseResult<List<BizOrderDateStatisticStatusMiddleRespVo>> getExportOrderStatisticAnalysisStatus(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticAnalysisStatus(reqVo);
    }

    /**
     * 内销订单分析表状态总金额
     */
    @ApiOperation("内销订单分析表状态总金额")
    @PostMapping("/domestic/order/analysis/status")
    public BaseResult<List<BizOrderDateStatisticStatusMiddleRespVo>> getDomesticOrderStatisticAnalysisStatus(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticAnalysisStatus(reqVo);
    }

    /**
     * 出口订单分析表状态总金额
     *
     * @param reqVo 请求参数
     * @return 状态总金额
     */
    @ApiOperation("出口订单收款分析")
    @PostMapping("/export/order/analysis/receive")
    public BaseResult<List<BizOrderDateStatisticReceiveMiddleRespVo>> getExportOrderStatisticAnalysisReceive(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticAnalysisReceive(reqVo);
    }

    /**
     * 内销订单分析表状态总金额
     *
     * @param reqVo 请求参数
     * @return 状态总金额
     */
    @ApiOperation("内销订单收款分析")
    @PostMapping("/domestic/order/analysis/receive")
    public BaseResult<List<BizOrderDateStatisticReceiveMiddleRespVo>> getDomesticOrderStatisticAnalysisReceive(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticAnalysisReceive(reqVo);
    }

    /**
     * 出口订单产品分类占比及金额
     *
     * @param reqVo 请求参数
     * @return 状态总金额
     */
    @ApiOperation("出口订单产品分类占比及金额")
    @PostMapping("/export/order/analysis/product")
    public BaseResult<List<BizOrderDateStatisticProductMiddleRespVo>> getExportOrderStatisticAnalysisProduct(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticAnalysisProduct(reqVo);
    }

    /**
     * 内销订单产品分类占比及金额
     *
     * @param reqVo 请求参数
     * @return 状态总金额
     */
    @ApiOperation("内销订单产品分类占比及金额")
    @PostMapping("/domestic/order/analysis/product")
    public BaseResult<List<BizOrderDateStatisticProductMiddleRespVo>> getDomesticOrderStatisticAnalysisProduct(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticAnalysisProduct(reqVo);
    }

    /**
     * 出口订单金额趋势分析
     */
    @ApiOperation("出口订单金额趋势分析")
    @PostMapping("/export/order/analysis/amount")
    public BaseResult<List<BizOrderDateStatisticAmountBottomRespVo>> getExportOrderStatisticAnalysisAmount(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getExportOrderStatisticAnalysisAmount(reqVo);
    }

    /**
     * 内销订单金额趋势分析
     */
    @ApiOperation("内销订单金额趋势分析")
    @PostMapping("/domestic/order/analysis/amount")
    public BaseResult<List<BizOrderDateStatisticAmountBottomRespVo>> getDomesticOrderStatisticAnalysisAmount(
            @RequestBody BizExportOrderStatisticReqVo reqVo) {
        return bizOrderStatisticService.getDomesticOrderStatisticAnalysisAmount(reqVo);
    }

}
