package com.huake.erp.hr.controller.attendance;

import com.huake.erp.hr.service.attendance.HrAttOverviewService;
import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 基础设置总览接口（配置指引 + 风险提示）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/settingOverview")
@Api(tags = "行政考勤基础设置总览接口")
public class HrAttOverviewController {

    @Resource
    private HrAttOverviewService hrAttOverviewService;

    @GetMapping("/overview")
    @ApiOperation("基础设置总览（配置指引 + 风险提示）")
    public BaseResult<HrAttOverviewRespVo> overview() {
        return hrAttOverviewService.overview();
    }
}
