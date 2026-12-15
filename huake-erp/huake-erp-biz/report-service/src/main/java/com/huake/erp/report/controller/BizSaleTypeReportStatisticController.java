package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleTypePieChartReqVo;
import com.huake.erp.business.vo.req.BizSaleTypeReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizSaleTypeCustomerSourceRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeFunnelRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypePieChartRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeStatisticsRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeTotalRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.BizSaleTypeReportStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

/**
 * 销售订单类型分析报表统计
 *
 * @author jiangzc
 * @since 2023-12-20
 **/
@RestController
@Api(tags = "销售订单类型分析报表统计")
@RequestMapping(ApiUrlConstant.REPORT)
public class BizSaleTypeReportStatisticController {

    @Resource
    private BizSaleTypeReportStatisticService reportStatisticService;

    /**
     * 销售订单类型分析报表
     *
     * @param request 查询条件
     */
    @ApiOperation("销售订单类型分析报表")
    @PostMapping("saleType/statistic")
    public BaseResult<Page<BizSaleTypeStatisticsRespVo>> getReportStatistic(@RequestBody BizSaleTypeReportStatisticReqVo request) {
        return reportStatisticService.getReportStatistic(request);
    }


    /**
     * 总计总额数据统计
     *
     * @param request 查询条件
     */
    @ApiOperation("总计总额数据统计")
    @PostMapping("saleType/total")
    public BaseResult<BizSaleTypeTotalRespVo> getTotalStatistic(@RequestBody BizSaleTypeReportStatisticReqVo request) {
        return reportStatisticService.getTotalStatistic(request);
    }

    /**
     * 分管人筛选列表
     *
     * @param request 查询条件
     */
    @ApiOperation("分管人筛选列表")
    @PostMapping("saleType/creators")
    public BaseResult<BizSaleTypeFunnelRespVo> getCreatorsAndDepts(@RequestBody BizSaleTypeReportStatisticReqVo request) {
        return reportStatisticService.getCreatorsAndDepts(request);
    }

    /**
     * 客户类型饼图
     *
     * @param request 查询条件
     */
    @ApiOperation("客户类型饼图")
    @PostMapping("saleType/cutomerSource/chart")
    public BaseResult<BizSaleTypeCustomerSourceRespVo> customerSourceList(@RequestBody BizSaleTypePieChartReqVo request) {
        return reportStatisticService.customerSourceList(request);
    }

    /**
     * 销售类型类型饼图
     *
     * @param request 查询条件
     */
    @ApiOperation("销售类型类型饼图")
    @PostMapping("saleType/chart")
    public BaseResult<BizSaleTypePieChartRespVo> saleTypeList(@RequestBody BizSaleTypePieChartReqVo request) {
        return reportStatisticService.saleTypeList(request);
    }


    /**
     * 销售订单统计表数据导出(当前筛选条件下数据)
     */
    @ApiOperation("销售订单统计表数据导出（当前筛选条件下数据）")
    @PostMapping("/saleType/export")
    public void export(@RequestBody BizSaleTypeReportStatisticReqVo request,
                       HttpServletResponse response) {
        reportStatisticService.excelExport(request, response);
    }


}
