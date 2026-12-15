package com.huake.erp.hr.controller.attendance;

import com.huake.erp.hr.service.attendance.HrAttFieldApprovalService;
import com.huake.erp.hr.vo.resp.attendance.HrAttFieldPunchApplyDetailRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/field-punch-apply")
@Api(tags = "行政考勤-外勤打卡审批")
public class HrAttFieldPunchApplyController {

    @Resource
    private HrAttFieldApprovalService fieldApprovalService;

    @GetMapping("/detail/{id}")
    @ApiOperation("查询外勤打卡审批详情")
    public BaseResult<HrAttFieldPunchApplyDetailRespVo> detail(
            @ApiParam(value = "审批单ID，即打卡事实ID", required = true) @PathVariable("id") Long id) {
        return BaseResult.ofSuccess(fieldApprovalService.detail(id));
    }
}
