package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaEditRecord;
import com.huake.erp.business.service.SaleQuotaEditRecordService;
import com.huake.erp.business.service.SaleQuotaStatisticsService;
import com.huake.erp.business.vo.resp.SaleQuotaCompanyStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptTrendRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDetailTopRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpMonthStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaOverviewTopRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.report.vo.req.quota.SaleQuotaReqVo;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售目标明细、概览报表
 *
 * @author kimi
 * @since 2025-11-24
 **/
@RestController
@Api(tags = "销售目标明细、概览报表")
@RequestMapping(ApiUrlConstant.BIZ + "sale/quota")
public class SaleQuotaStatisticsController {
    @Resource
    private SaleQuotaStatisticsService saleQuotaStatisticsService;
    @Resource
    private SaleQuotaEditRecordService saleQuotaEditRecordService;

    @ApiOperation("销售目标部门下拉")
    @GetMapping("/overview/dept/{year}")
    public BaseResult<List<DeptIdName>> queryOverviewDept(@PathVariable Integer year) {
        return BaseResult.ofSuccess(saleQuotaStatisticsService.queryOverviewDept(year));
    }

    @ApiOperation("销售目标员工下拉")
    @GetMapping("/overview/user/{year}/{deptId}")
    public BaseResult<List<UserIdName>> queryOverviewUser(@PathVariable Integer year, @PathVariable Long deptId) {
        return BaseResult.ofSuccess(saleQuotaStatisticsService.queryOverviewUser(year, deptId));
    }

    @ApiOperation("销售目标概览顶部统计")
    @PostMapping("/overview/top")
    public BaseResult<SaleQuotaOverviewTopRespVo> queryOverviewTop(@RequestBody SaleQuotaStatisticsReqVo reqVo) {
        return saleQuotaStatisticsService.queryOverviewTop(reqVo);
    }

    /**
     * 公司级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaCompanyStatisticsRespVo> 公司级目标统计
     */
    @ApiOperation("公司级目标统计")
    @PostMapping("/company")
    public BaseResult<Page<SaleQuotaCompanyStatisticsRespVo>> queryCompanyStatistics(@RequestBody PageVO pageVO) {
        return saleQuotaStatisticsService.queryCompanyStatistics(pageVO);
    }

    /**
     * 部门级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaDeptStatisticsRespVo> 部门级目标统计
     */
    @ApiOperation("部门级目标统计")
    @PostMapping("/dept")
    public BaseResult<Page<SaleQuotaDeptStatisticsRespVo>> queryDeptStatistics(@RequestBody SaleQuotaStatisticsReqVo pageVO) {
        return saleQuotaStatisticsService.queryDeptStatistics(pageVO);
    }

    /**
     * 员工级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaEmpStatisticsRespVo> 员工级目标统计
     */
    @ApiOperation("员工级目标统计")
    @PostMapping("/emp")
    public BaseResult<Page<SaleQuotaEmpStatisticsRespVo>> queryEmpStatistics(@RequestBody SaleQuotaStatisticsReqVo pageVO) {
        return saleQuotaStatisticsService.queryEmpStatistics(pageVO);
    }

    @ApiOperation("销售目标概览达成趋势")
    @PostMapping("/overview/trend")
    public BaseResult<List<SaleQuotaDeptTrendRespVo>> queryOverviewStatisticsTrend(@RequestBody SaleQuotaStatisticsReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaStatisticsService.queryOverviewStatisticsTrend(reqVo));
    }

    @ApiOperation("销售目标明细顶部统计")
    @PostMapping("/detail/top")
    public BaseResult<SaleQuotaDetailTopRespVo> queryDetailTop(@RequestBody SaleQuotaStatisticsReqVo reqVo) {
        return saleQuotaStatisticsService.queryDetailTop(reqVo);
    }

    @ApiOperation("销售目标明细列表")
    @PostMapping("/detail/list")
    public BaseResult<Page<SaleQuotaEmpMonthStatisticsRespVo>> queryDetailUserMonthPerformanceQuota(@RequestBody SaleQuotaStatisticsReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaStatisticsService.queryDetailUserMonthPerformanceQuota(reqVo));
    }

    @ApiOperation("员工销售目标明细操作记录")
    @PostMapping("/detail/record")
    public BaseResult<Page<SaleQuotaEditRecord>> queryPage(@RequestBody SaleQuotaReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaEditRecordService.queryPage(reqVo));
    }

    @ApiOperation("销售目标明细达成趋势")
    @PostMapping("/detail/trend")
    public BaseResult<List<SaleQuotaDeptTrendRespVo>> queryDetailStatisticsTrend(@RequestBody SaleQuotaStatisticsReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaStatisticsService.queryDetailStatisticsTrend(reqVo));
    }

}
