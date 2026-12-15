package com.huake.erp.workflow.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsReConfig;
import com.huake.erp.workflow.service.PcsReConfigService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-31
 */
@RestController
@Api(tags = "流程开关管理")
@RequestMapping(ApiUrlConstant.WORKFLOW + "/re/config")
public class PcsReConfigController {

    @Resource
    private PcsReConfigService pcsReConfigService;

    /**
     * 查询模块下的所有审核配置
     *
     * @param moduleId 模块ID
     * @return list
     */
    @PostMapping("list/{moduleId}")
    @ApiOperation(value = "查询模块下的所有审核配置")
    public BaseResult<List<PcsReConfig>> list(@PathVariable("moduleId") Long moduleId) {
        return BaseResult.ofSuccess(pcsReConfigService.list(moduleId));
    }

    /**
     * 开/关
     *
     * @param config entity
     * @return result
     */
    @PostMapping("switch")
    @ApiOperation(value = "开/关")
    @SysLog(value = "开/关", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateConfig(PcsReConfig config) {
        return pcsReConfigService.updateConfig(config);
    }
}
