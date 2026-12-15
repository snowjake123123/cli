package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.HrEmployeeParamSettingService;
import com.huake.erp.hr.vo.req.HrParamOrgSettingUpdateVo;
import com.huake.erp.hr.vo.resp.HrParamSettingRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@RestController
@ApiModel(value = "员工设置")
@RequestMapping(ApiUrlConstant.HR + "employee/param")
public class HrEmployeeParamSettingsController {

    @Resource
    private HrEmployeeParamSettingService hrParamSettingService;

    @GetMapping("detail")
    @ApiOperation(value = "查询自定义参数")
    public BaseResult<List<HrParamSettingRespVo>> getByModuleIds(@RequestParam List<Integer> moduleIds) {
        return BaseResult.ofSuccess(hrParamSettingService.getSettingsRespVoByModuleIds(moduleIds));
    }

    @PostMapping(value = "set")
    @ApiOperation(value = "设置系统参数")
    @SysLog(value = "设置系统参数", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> setValue(@Validated @RequestBody HrParamOrgSettingUpdateVo updateVo) {
        return this.hrParamSettingService.setValue(updateVo);
    }

}
