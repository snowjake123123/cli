package com.huake.erp.report.controller;

import com.huake.erp.business.vo.req.BizSaleReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.BizSaleReportStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

/**
 * 销售订单报表统计
 *
 * @author kimi
 * @since 2023-12-06
 **/
@RestController
@Api(tags = "销售订单报表统计")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.BIZ)
public class BizSaleReportStatisticController {

    @Resource
    private BizSaleReportStatisticService reportStatisticService;

    /**
     * 销售订单统计表数据导出
     */
    @ApiOperation("销售订单统计表数据导出")
    @PostMapping("/sale/export")
    public void export(@RequestBody BizSaleReportStatisticReqVo request,
                       HttpServletResponse response) {
        reportStatisticService.excelExport(request, response);
    }

    /**
     * 销售订单统计
     *
     * @param request 查询条件
     */
    @ApiOperation("销售订单统计")
    @PostMapping("sale")
    public BaseResult<BizSaleStatisticsRespVo> sale(@RequestBody BizSaleReportStatisticReqVo request) {
        return reportStatisticService.sale(request);
    }


}
