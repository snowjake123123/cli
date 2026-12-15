package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttLeaveTypeService;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveTypePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveTypeSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypeDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypePageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 行政考勤假期类型接口。
 *
 * @author lwk
 * @since 2026-09-08
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/leaveType")
@Api(tags = "行政考勤假期类型接口")
public class HrAttLeaveTypeController {

    @Resource
    private HrAttLeaveTypeService hrAttLeaveTypeService;

    @PostMapping("/page")
    @ApiOperation("假期类型分页")
    public BaseResult<Page<HrAttLeaveTypePageRespVo>> page(@RequestBody HrAttLeaveTypePageReqVo reqVo) {
        return hrAttLeaveTypeService.page(reqVo);
    }

    @GetMapping("/downList/{templateType}")
    @ApiOperation("按模板类型查询假期下拉")
    public BaseResult<List<DownListVo>> downList(@PathVariable("templateType") Integer templateType) {
        return BaseResult.ofSuccess(hrAttLeaveTypeService.downListByTemplateType(templateType));
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("假期类型详情")
    public BaseResult<HrAttLeaveTypeDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttLeaveTypeService.detail(id);
    }

    @PostMapping("/save")
    @ApiOperation("新增假期类型")
    @SysLog(value = "新增假期类型", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated(InsertGroup.class) @RequestBody HrAttLeaveTypeSaveReqVo reqVo) {
        return hrAttLeaveTypeService.save(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改假期类型")
    @SysLog(value = "修改假期类型", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Validated(UpdateGroup.class) @RequestBody HrAttLeaveTypeSaveReqVo reqVo) {
        return hrAttLeaveTypeService.update(reqVo);
    }

    @PostMapping("/enableOrDisable")
    @ApiOperation("启用/停用假期类型（批量）")
    @SysLog(value = "启用/停用假期类型", logType = LogEnumType.UPDATE)
    public BaseResult<Void> enableOrDisable(@Validated @RequestBody HrEnableOrDisableReqVo reqVo) {
        return hrAttLeaveTypeService.enableOrDisable(reqVo);
    }

    @PostMapping("/remove")
    @ApiOperation("批量删除假期类型（启用中禁止删除）")
    @SysLog(value = "删除假期类型", logType = LogEnumType.DEL)
    public BaseResult<Void> remove(@RequestBody List<Long> ids) {
        return hrAttLeaveTypeService.remove(ids);
    }
}
