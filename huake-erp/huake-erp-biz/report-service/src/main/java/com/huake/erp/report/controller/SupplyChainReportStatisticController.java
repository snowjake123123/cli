package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.resp.SupplyChainReportStatisticTopVo;
import com.huake.erp.bp.vo.resp.SupplyChainReportStatisticVo;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.SupplyChainReportStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author jiangzc
 * @since 2023-12-14
 */

@RestController
@Api(tags = "供应链运维统计报表")
@RequestMapping(ApiUrlConstant.REPORT)
public class SupplyChainReportStatisticController {

    @Resource
    private SupplyChainReportStatisticService supplyChainReportStatisticService;

    /**
     * 供应链运维统计报表
     *
     * @param request 查询条件
     * @return #{@link SupplyChainReportStatisticVo}
     */
    @ApiOperation("供应链运维统计报表")
    @PostMapping("supplyChain/statistic")
    public BaseResult<Page<SupplyChainReportStatisticVo>> getStatistic(
            @RequestBody StatisticCommonReqVo request) {
        return supplyChainReportStatisticService.getStatistic(request);
    }

    /**
     * 供应链运维统计报表(顶部数据)
     *
     * @param request 查询条件
     * @return #{@link SupplyChainReportStatisticTopVo}
     */
    @ApiOperation("供应链运维统计报表(顶部数据)")
    @PostMapping("supplyChain/statistic/total")
    public BaseResult<SupplyChainReportStatisticTopVo> getTotalStatistic(
            @RequestBody StatisticCommonReqVo request) {
        return supplyChainReportStatisticService.getStatisticTotal(request);
    }
}
