package com.huake.erp.workbenches.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.workbenches.service.StatDayOrderCollectionService;
import com.huake.erp.workbenches.vo.resp.EmployeeDailyReportVo;
import com.huake.erp.workbenches.vo.resp.StatDailyReportVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 天收款信息表 服务类
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.WORK_BENCH + "day/order/collection")
@Api(tags = "每日战报")
public class StatDayOrderCollectionController {

    @Resource
    private StatDayOrderCollectionService statDayOrderCollectionService;

    /**
     * 每日战报（团队）数据获取
     *
     * @return 每日战报（团队）数据获取
     */
    @GetMapping(value = "teamDailyReport")
    @ApiOperation("工作台-每日战报（团队）")
    public BaseResult<StatDailyReportVo> teamDailyReport(@RequestParam String date) {
        return statDayOrderCollectionService.teamDailyReport(date);
    }

    /**
     * 每日战报（员工）数据获取
     *
     * @return 每日战报（员工）数据获取
     */
    @GetMapping(value = "employeeDailyReport")
    @ApiOperation("工作台-每日战报（员工）")
    public BaseResult<EmployeeDailyReportVo> employeeDailyReport(@RequestParam String date) {
        return statDayOrderCollectionService.employeeDailyReport(date);
    }

}
