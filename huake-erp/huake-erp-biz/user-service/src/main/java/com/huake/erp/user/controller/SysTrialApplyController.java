package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysTrialApply;
import com.huake.erp.user.service.SysTrialApplyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping(ApiUrlConstant.USER + "trial/apply")
@Api(tags = "试用申请管理")
public class SysTrialApplyController {

    @Resource
    private SysTrialApplyService sysTrialApplyService;

    @PostMapping("insert")
    @ApiOperation("申请试用")
    public BaseResult<Object> insertTrialApply(@RequestBody SysTrialApply sysTrialApply) {
        return sysTrialApplyService.insertTrialApply(sysTrialApply);
    }

    @PostMapping("testHandleExpire")
    public BaseResult<Object> testHandleExpire() {
        sysTrialApplyService.handleExpire();
        return BaseResult.ofSuccess();
    }

}
