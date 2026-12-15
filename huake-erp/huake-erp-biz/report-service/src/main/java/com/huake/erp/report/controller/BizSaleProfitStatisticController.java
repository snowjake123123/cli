package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticPageReq;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticSumReq;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticPageResp;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticSumResp;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.BizSaleProfitStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@RestController
@Api(tags = "销售订单利润报表统计")
@RequestMapping(ApiUrlConstant.REPORT + "sale")
public class BizSaleProfitStatisticController {

    @Resource
    private BizSaleProfitStatisticService saleProfitStatisticService;


    @ApiOperation("销售订单利润统计分页接口")
    @PostMapping("profit/page")
    public BaseResult<Page<BizSaleProfitStatisticPageResp>> getSaleProfitOperationStatistic(
            @RequestBody BizSaleProfitStatisticPageReq request) {
        return saleProfitStatisticService.getSaleProfitOperationStatistic(request);
    }

    @ApiOperation("销售订单利润报表统计")
    @PostMapping("profit/sum")
    public BaseResult<BizSaleProfitStatisticSumResp> sum(@Validated @RequestBody BizSaleProfitStatisticSumReq reportVo) {
        return saleProfitStatisticService.sum(reportVo);
    }

    @ApiOperation("制单人列表")
    @PostMapping("profit/creators")
    public BaseResult<List<DownListVo>> creators(@RequestBody BizSaleProfitStatisticSumReq reportVo) {
        return saleProfitStatisticService.creators(reportVo);
    }

    @ApiOperation("所属部门列表")
    @PostMapping("profit/depts")
    public BaseResult<List<DownListVo>> depts(@RequestBody BizSaleProfitStatisticSumReq reportVo) {
        return saleProfitStatisticService.depts(reportVo);
    }

    @ApiOperation("销售订单利润统计导出")
    @PostMapping("export")
    public void excelExport(@RequestBody BizSaleProfitStatisticPageReq reqVo, HttpServletResponse response) {
        saleProfitStatisticService.excelExport(reqVo, response);
    }

}
