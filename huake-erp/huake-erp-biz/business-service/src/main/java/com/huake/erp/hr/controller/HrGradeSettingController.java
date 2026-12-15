package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.HrGradeSettingService;
import com.huake.erp.hr.vo.req.HrGradeSettingVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 职级设置 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeSetting")
@Api(tags = "职级设置接口")
public class HrGradeSettingController {

    @Resource
    private HrGradeSettingService hrGradeSettingService;

    @GetMapping("/get")
    @ApiOperation("查询设置")
    public BaseResult<HrGradeSettingVo> get() {
        return hrGradeSettingService.get();
    }

    @PostMapping("/save")
    @ApiOperation("保存设置")
    @SysLog(value = "保存职级设置", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> save(@Valid @RequestBody HrGradeSettingVo saveVo) {
        return hrGradeSettingService.save(saveVo);
    }

    @PostMapping("/initPresetSettings")
    @ApiOperation("预置职级设置数据")
    @SysLog(value = "预置职级设置数据", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> initPresetSettings() {
        return hrGradeSettingService.initPresetSettings();
    }
}
