package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttStatService;
import com.huake.erp.hr.vo.req.attendance.HrAttStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatAbnormalPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatTrendRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 考勤统计查询接口。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "att/stat")
@Api(tags = "考勤统计")
public class HrAttStatController {

    @Resource
    private HrAttStatService hrAttStatService;

    @PostMapping("/overview")
    @ApiOperation("考勤统计顶部指标")
    public BaseResult<HrAttStatOverviewRespVo> overview(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.overview(reqVo);
    }

    @PostMapping("/dept")
    @ApiOperation("考勤统计部门分页")
    public BaseResult<Page<HrAttStatDeptPageRespVo>> dept(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.dept(reqVo);
    }

    @PostMapping("/dept/options")
    @ApiOperation("考勤统计可见部门候选")
    public BaseResult<List<HrAttStatDeptOptionRespVo>> deptOptions() {
        return hrAttStatService.deptOptions(new HrAttStatQueryReqVo());
    }

    @PostMapping("/employee/options")
    @ApiOperation("考勤统计可见人员候选")
    public BaseResult<List<HrAttStatEmployeeOptionRespVo>> employeeOptions(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.employeeOptions(reqVo);
    }

    @PostMapping("/employee")
    @ApiOperation("考勤统计人员日明细")
    public BaseResult<HrAttStatEmployeeResultRespVo> employee(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.employee(reqVo);
    }

    @PostMapping("/abnormal")
    @ApiOperation("考勤统计异常清单")
    public BaseResult<Page<HrAttStatAbnormalPageRespVo>> abnormal(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.abnormal(reqVo);
    }

    @PostMapping("/trend")
    @ApiOperation("考勤统计平均工时趋势")
    public BaseResult<List<HrAttStatTrendRespVo>> trend(@RequestBody HrAttStatQueryReqVo reqVo) {
        return hrAttStatService.trend(reqVo);
    }

    @PostMapping("/export")
    @ApiOperation("考勤统计多Sheet导出")
    @SysLog(value = "考勤统计导出", logType = LogEnumType.DOWNLOAD)
    public void export(@RequestBody HrAttStatQueryReqVo reqVo, HttpServletResponse response) throws IOException {
        hrAttStatService.export(reqVo, response);
    }
}
