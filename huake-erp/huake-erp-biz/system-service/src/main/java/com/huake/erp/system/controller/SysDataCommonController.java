package com.huake.erp.system.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysSortUpsertVo;
import com.huake.erp.system.service.SysDataCommonService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@Api(tags = "基础资料-辅助资料-计量单位-公共业务")
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + ApiUrlConstant.COMMON)
public class SysDataCommonController {
    @Resource
    private SysDataCommonService commonService;

    @ApiOperation(value = "排序", notes = "sort")
    @PostMapping("/sort")
    public BaseResult<Object> sort(@RequestBody SysSortUpsertVo sortUpsertVo) {
        return commonService.sort(sortUpsertVo);
    }
}
