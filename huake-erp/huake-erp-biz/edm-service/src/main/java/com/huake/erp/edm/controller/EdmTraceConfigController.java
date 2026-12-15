package com.huake.erp.edm.controller;

import com.huake.erp.edm.service.EdmTraceConfigService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmTraceConfig;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * EDM追踪开关
 *
 * @author xiaokang
 * @since 2024-07-17
 */
@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "trace/config")
@Api(tags = "EDM追踪开关")
public class EdmTraceConfigController {

    @Resource
    private EdmTraceConfigService edmTraceConfigService;


    /**
     * 查询追踪开关
     *
     * @return 单条数据
     */
    @GetMapping("switch")
    @ApiOperation(value = "查询追踪开关")
    public BaseResult<EdmTraceConfig> querySwitch() {
        return BaseResult.ofSuccess(edmTraceConfigService.querySwitch());
    }

    /**
     * 修改追踪开关
     *
     * @param traceSwitch 开关
     * @return 新增结果
     */
    @PostMapping(value = "upsert")
    @ApiOperation(value = "修改追踪开关")
    @SysLog(value = "修改追踪开关", logType = LogEnumType.INSERT)
    public BaseResult<EdmTraceConfig> upsert(@RequestParam Boolean traceSwitch) {
        return edmTraceConfigService.upsert(traceSwitch);
    }


}


