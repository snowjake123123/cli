package com.huake.erp.hr.controller;

import com.huake.erp.hr.entity.HrGradeLevelMapping;
import com.huake.erp.hr.service.HrGradeLevelMappingService;
import com.huake.erp.hr.vo.resp.HrGradeLevelMappingRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 职级等级映射 控制器
 *
 * @author lwk
 * @since 2026-07-03
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeLevelMapping")
@Api(tags = "职级等级映射接口")
public class HrGradeLevelMappingController {

    @Resource
    private HrGradeLevelMappingService hrGradeLevelMappingService;

    @GetMapping("list")
    @ApiOperation("查询等级映射列表")
    public BaseResult<List<HrGradeLevelMappingRespVo>> list() {
        return hrGradeLevelMappingService.listAll();
    }

    @PostMapping("save")
    @ApiOperation("保存等级映射")
    @SysLog(value = "保存职级等级映射", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> save(@RequestBody List<HrGradeLevelMapping> mappings) {
        return hrGradeLevelMappingService.save(mappings);
    }

    @PostMapping("copyPresetData")
    @ApiOperation("复制预置数据到所有组织")
    @SysLog(value = "复制预置职级等级映射", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> copyPresetData() {
        return hrGradeLevelMappingService.copyPresetData();
    }
}
