package com.huake.erp.report.controller.sale;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.report.service.sale.BizSalesQuotationAnalysisReportService;
import com.huake.erp.report.vo.req.sale.BizSalesQuotationAnalysisReportReqVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisDetailRespVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisStatisticsRespVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售报价分析表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Api(tags = "销售报价分析表")
@RestController
@RequestMapping(ApiUrlConstant.REPORT + "sale/quotation/analysis")
public class BizSalesQuotationAnalysisReportController {

    @Resource
    private BizSalesQuotationAnalysisReportService salesQuotationAnalysisReportService;


    @ApiOperation("获取销售报价分析表统计数据")
    @PostMapping("/statistics")
    public BaseResult<BizSalesQuotationAnalysisStatisticsRespVO> getSalesQuotationAnalysisStatistics(
           @RequestBody BizSalesQuotationAnalysisReportReqVO reqVO) {
        return BaseResult.ofSuccess(salesQuotationAnalysisReportService.getSalesQuotationAnalysisStatistics(reqVO));
    }

    @ApiOperation("获取销售报价分析表明细数据")
    @PostMapping("/detail")
    public BaseResult<Page<BizSalesQuotationAnalysisDetailRespVO>> getSalesQuotationAnalysisDetail(
            @RequestBody BizSalesQuotationAnalysisReportReqVO reqVO) {
        return BaseResult.ofSuccess(salesQuotationAnalysisReportService.getSalesQuotationAnalysisDetail(reqVO));
    }

    @ApiOperation("用户选择下拉框")
    @PostMapping("/dropDown/user")
    public BaseResult<List<UserIdName>> userDropDownBox(@RequestBody BizSalesQuotationAnalysisReportReqVO reqVO) {
        return BaseResult.ofSuccess(salesQuotationAnalysisReportService.userDropDownBox(reqVO));
    }

    @ApiOperation("部门选择下拉框")
    @PostMapping("/dropDown/dept")
    public BaseResult<List<DeptIdName>> deptDropDownBox(@RequestBody BizSalesQuotationAnalysisReportReqVO reqVO) {
        return BaseResult.ofSuccess(salesQuotationAnalysisReportService.deptDropDownBox(reqVO));
    }
}
