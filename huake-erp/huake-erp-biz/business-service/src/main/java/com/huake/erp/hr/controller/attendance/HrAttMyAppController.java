package com.huake.erp.hr.controller.attendance;

import com.huake.erp.hr.service.attendance.HrAttMyAttendanceService;
import com.huake.erp.hr.vo.req.attendance.HrAttMyDayReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttMyMonthReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttMyMonthRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 我的统计-App只读接口，身份由共用业务服务从登录态解析。
 *
 * @author lwk
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/my/app")
@Api(tags = "行政考勤-我的统计-App")
public class HrAttMyAppController {

    @Resource
    private HrAttMyAttendanceService myAttendanceService;

    /**
     * 查询本人完整月历、节假日及截至今天的月统计。
     *
     * @param request 自然月
     * @return 两端共用的月度响应
     */
    @PostMapping("/month")
    @ApiOperation("查询本人月历与月统计")
    public BaseResult<HrAttMyMonthRespVo> month(@Validated @RequestBody HrAttMyMonthReqVo request) {
        return myAttendanceService.month(request);
    }

    /**
     * 查询本人指定日结果、有效节点及独立逐单申请。
     *
     * @param request 业务日期
     * @return 两端共用的指定日响应
     */
    @PostMapping("/day")
    @ApiOperation("查询本人指定日考勤详情")
    public BaseResult<HrAttMyDayRespVo> day(@Validated @RequestBody HrAttMyDayReqVo request) {
        return myAttendanceService.day(request);
    }

}
