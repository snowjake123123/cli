package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.crm.CrmDealStatisticReqVo;
import com.huake.erp.business.vo.req.crm.CrmFollowUpMethodStatisticReqVo;
import com.huake.erp.business.vo.resp.crm.CrmDealStatisticRespVo;
import com.huake.erp.business.vo.resp.crm.CrmFollowUpMethodStatisticRespVo;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.req.CrmTypeStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordStatisticVo;
import com.huake.erp.crm.vo.resp.CrmCustomerTypeStatisticVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticChartVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CrmSourceStatisticRespVo;
import com.huake.erp.crm.vo.resp.CrmTypeStatisticRespVo;
import com.huake.erp.crm.vo.resp.CustomerAreaDistributionVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.CrmDealStatisticService;
import com.huake.erp.report.service.CrmFollowUpMethodService;
import com.huake.erp.report.service.CrmReportStatisticService;
import com.huake.erp.report.service.es.CrmReportStatisticEsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 客户报表统计
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@RestController
@Api(tags = "客户报表统计")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.CRM)
public class CrmReportStatisticController {

    @Resource
    private CrmReportStatisticService crmReportStatisticService;

    @Resource
    private CrmReportStatisticEsService crmReportStatisticEsService;

    @Resource
    private CrmFollowUpMethodService crmFollowUpMethodService;

    @Resource
    private CrmDealStatisticService crmDealStatisticService;

    /**
     * 客户运营统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户运营统计")
    @PostMapping("operation")
    public BaseResult<Page<CrmOperationStatisticVo>> getOperationStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getOperationStatistic(request);
    }

    /**
     * 客户运营统计图表
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户运营统计图表")
    @PostMapping("operation/chart")
    public BaseResult<CrmOperationStatisticChartVo> getOperationStatisticChart(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getOperationStatisticChart(request);
    }

    /**
     * 客户运营统计导出
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户运营统计导出")
    @PostMapping("operation/export")
    public BaseResult<Page<CrmOperationStatisticVo>> exportOperationStatistic(
            @RequestBody CrmOperationStatisticReqVo request, HttpServletResponse response) {
        return crmReportStatisticService.exportOperationStatistic(request, response);
    }


    /**
     * 客户分布报表统计-按洲
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户分布报表统计-按洲")
    @PostMapping("distribution")
    public BaseResult<List<CustomerAreaDistributionVo>> getDistributionStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getDistributionStatistic(request);
    }


    /**
     * 客户分布报表统计-按国家
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户分布报表统计-按国家")
    @PostMapping("distribution/country")
    public BaseResult<List<CustomerAreaDistributionVo>> getDistributionStatisticByCountry(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getDistributionStatisticByCountry(request);
    }


    /**
     * 客户来源分析统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户来源分析统计")
    @PostMapping("source")
    public BaseResult<List<CustomerAreaDistributionVo>> getSourceStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getSourceStatistic(request);
    }

    /**
     * 客户来源分析统计
     * @param request 查询条件
     * @return #{@link CrmSourceStatisticRespVo}
     */
    @ApiOperation("客户来源统计表")
    @PostMapping("source/statistic")
    public BaseResult<CrmSourceStatisticRespVo> exportSourceStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticEsService.exportSourceStatistic(request);
    }

    /**
     * 客户跟进方式统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户跟进方式统计")
    @PostMapping("followUp")
    public BaseResult<CrmContactRecordStatisticVo> getFollowUpStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticService.getFollowUpStatistic(request);
    }

    /**
     * 客户跟进方式报表下载
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("客户跟进方式报表下载")
    @PostMapping(value = "followUp/export")
    public void followUpStatisticExport(@RequestBody CrmOperationStatisticReqVo request, HttpServletResponse response)
            throws IOException {
        crmReportStatisticService.followUpStatisticExport(request, response);
    }

    /**
     * 客户分类统计
     *
     * @param request 查询条件
     */
    @ApiOperation("客户分类统计")
    @PostMapping("type")
    public BaseResult<CrmCustomerTypeStatisticVo> getCrmTypeStatistic(
            @RequestBody CrmTypeStatisticReqVo request) {
        return crmReportStatisticService.getCrmTypeStatistic(request);
    }

    /**
     * 客户分类统计
     *
     * @param request 查询条件
     */
    @ApiOperation("客户分类统计")
    @PostMapping("type/statistic")
    public BaseResult<CrmTypeStatisticRespVo> typeStatistic(
            @RequestBody CrmOperationStatisticReqVo request) {
        return crmReportStatisticEsService.typeStatistic(request);
    }

    @ApiOperation("客户跟进方式统计报表")
    @PostMapping("followUp/method/statistic")
    public BaseResult<CrmFollowUpMethodStatisticRespVo> getFollowUpStatistic(
            @RequestBody CrmFollowUpMethodStatisticReqVo reqVo) {
        return crmFollowUpMethodService.getFollowUpStatistic(reqVo);
    }

    @ApiOperation("成交客户分析表")
    @PostMapping("deal/statistic")
    public BaseResult<CrmDealStatisticRespVo> getDealStatistic(@RequestBody CrmDealStatisticReqVo reqVo) {
        return crmDealStatisticService.getDealStatistic(reqVo);
    }

}
