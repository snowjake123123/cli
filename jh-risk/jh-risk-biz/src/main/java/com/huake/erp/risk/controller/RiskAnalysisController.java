package com.huake.erp.risk.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskAuditLog;
import com.huake.erp.risk.model.vo.req.RiskAuditLogReqVo;
import com.huake.erp.risk.model.vo.req.RiskSimulateReqVo;
import com.huake.erp.risk.model.vo.req.RiskUsageReqVo;
import com.huake.erp.risk.model.vo.resp.RiskOverviewVo;
import com.huake.erp.risk.model.vo.resp.RiskUsageMatrixVo;
import com.huake.erp.risk.service.RiskAuditLogService;
import com.huake.erp.risk.service.RiskSimulateService;
import com.huake.erp.risk.service.RiskStatService;
import com.huake.erp.risk.service.RiskUsageService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 风控-使用量矩阵、概览统计与操作审计控制层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/analysis")
@Api(tags = "数据泄露风控-使用量与统计")
public class RiskAnalysisController {

    @Resource
    private RiskUsageService riskUsageService;

    @Resource
    private RiskStatService riskStatService;

    @Resource
    private RiskAuditLogService riskAuditLogService;

    @Resource
    private RiskSimulateService riskSimulateService;

    /**
     * 使用量矩阵（行=用户，列=受控模块）
     *
     * @param reqVo 筛选条件
     * @return 矩阵数据
     */
    @PostMapping("usageMatrix")
    @ApiOperation(value = "使用量矩阵", notes = "pageNum|pageSize|statDate|deptId|keyword|status")
    public BaseResult<RiskUsageMatrixVo> usageMatrix(@RequestBody RiskUsageReqVo reqVo) {
        return riskUsageService.matrix(reqVo);
    }

    /**
     * 风控概览统计
     *
     * @param days 统计天数，默认 7 天，最大 90 天
     * @return 概览数据
     */
    @GetMapping("overview")
    @ApiOperation(value = "风控概览统计", notes = "days 默认7最大90")
    public BaseResult<RiskOverviewVo> overview(@RequestParam(value = "days", required = false) Integer days) {
        return riskStatService.overview(days);
    }

    /**
     * 风控配置操作审计日志
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("auditLog/page")
    @ApiOperation(value = "风控操作审计日志", notes = "pageNum|pageSize|action|target|时间区间")
    public BaseResult<Page<RiskAuditLog>> auditLogPage(@RequestBody RiskAuditLogReqVo reqVo) {
        return riskAuditLogService.pageAuditLog(reqVo);
    }

    /**
     * 模拟风控操作（访问/通过人机验证/临时解锁）
     *
     * @param reqVo 模拟参数
     * @return 结果
     */
    @PostMapping("simulate")
    @ApiOperation(value = "模拟风控操作", notes = "userId|moduleId|action(ACCESS/CAPTCHA/UNLOCK)|count")
    public BaseResult<Void> simulate(@RequestBody RiskSimulateReqVo reqVo) {
        return riskSimulateService.simulate(reqVo);
    }

}
