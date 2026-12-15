package com.huake.erp.hr.controller.attendance;

import com.huake.erp.hr.service.attendance.HrAttAdminService;
import com.huake.erp.hr.vo.req.attendance.HrAttAdminSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdminRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 行政考勤管理员接口（名单式：列表 + 整体保存）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/admin")
@Api(tags = "行政考勤管理员接口")
public class HrAttAdminController {

    @Resource
    private HrAttAdminService hrAttAdminService;

    @GetMapping("/list")
    @ApiOperation("考勤管理员列表")
    public BaseResult<List<HrAttAdminRespVo>> listAdmins() {
        return hrAttAdminService.listAdmins();
    }

    @PostMapping("/save")
    @ApiOperation("整体保存考勤管理员名单（校验非空与禁用后整体替换）")
    @SysLog(value = "保存考勤管理员", logType = LogEnumType.UPDATE)
    public BaseResult<Void> save(@Validated @RequestBody HrAttAdminSaveReqVo reqVo) {
        return hrAttAdminService.save(reqVo);
    }
}
