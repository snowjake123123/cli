package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttSignInStatService;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatAbnormalRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatRankRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatSummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatTrendRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * PC签到统计四区块只读接口。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/sign-in-stat")
@Api(tags = "行政考勤-签到统计")
public class HrAttSignInStatController {
    @Resource
    private HrAttSignInStatService statService;

    /**
     * 查询五指标及当前范围能力。
     */
    @PostMapping("/summary")
    @ApiOperation("签到统计指标卡")
    public BaseResult<HrAttSignInStatSummaryRespVo> summary(@RequestBody HrAttSignInStatQueryReqVo reqVo) {
        return BaseResult.ofSuccess(statService.summary(reqVo));
    }

    /**
     * 查询自然周期内的签到与异常双序列。
     */
    @PostMapping("/trend")
    @ApiOperation("签到趋势（日/周/月/季度）")
    public BaseResult<List<HrAttSignInStatTrendRespVo>> trend(@RequestBody HrAttSignInStatQueryReqVo reqVo) {
        return BaseResult.ofSuccess(statService.trend(reqVo));
    }

    /**
     * 查询当前可用维度的数据库分页排行。
     */
    @PostMapping("/rank")
    @ApiOperation("签到排行（人员/对象/部门）")
    public BaseResult<Page<HrAttSignInStatRankRespVo>> rank(@RequestBody HrAttSignInStatQueryReqVo reqVo) {
        return BaseResult.ofSuccess(statService.rank(reqVo));
    }

    /**
     * 查询最近十条最终异常。
     */
    @PostMapping("/recent-abnormal")
    @ApiOperation("最近异常签到")
    public BaseResult<List<HrAttSignInStatAbnormalRespVo>> recentAbnormal(@RequestBody HrAttSignInStatQueryReqVo reqVo) {
        return BaseResult.ofSuccess(statService.recentAbnormal(reqVo));
    }
}
