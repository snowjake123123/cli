package com.huake.erp.workflow.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsFlowParamSetting;
import com.huake.erp.workflow.service.PcsFlowParamSettingService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 流程参数设置
 *
 * @author kimi
 * @since 2024-10-24
 **/
@RestController
@Api(tags = "流程参数设置")
@RequestMapping(ApiUrlConstant.WORKFLOW + "v1/paramSetting")
public class PcsFlowParamSettingController {
    @Resource
    private PcsFlowParamSettingService paramSettingService;

    @PostMapping("get")
    @ApiOperation(value = "查询流程设置参数")
    @SysLog(value = "查询流程设置参数", logType = LogEnumType.QUERY)
    public BaseResult<PcsFlowParamSetting> get() {
        return BaseResult.ofSuccess(paramSettingService.get());
    }

    @PostMapping("set")
    @ApiOperation(value = "设置流程设置参数")
    @SysLog(value = "设置流程设置参数", logType = LogEnumType.UPSERT)
    public BaseResult<Object> set(@RequestBody PcsFlowParamSetting paramSetting) {
        return paramSettingService.set(paramSetting);
    }
}
