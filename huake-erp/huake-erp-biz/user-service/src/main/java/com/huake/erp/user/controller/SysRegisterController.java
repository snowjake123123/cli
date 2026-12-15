package com.huake.erp.user.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.service.SysRegisterService;
import com.huake.erp.user.vo.req.SysRegisterBindVo;
import com.huake.erp.user.vo.req.SysRegisterVo;
import com.huake.erp.user.vo.resp.SysRegisterExpireRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 用户邀请注册管理控制层
 *
 * @author lwk
 * @since 2025-08-20
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "register")
@Api(tags = "用户注册管理")
public class SysRegisterController {

    @Resource
    private SysRegisterService sysRegisterService;

    @PostMapping("checkDuplicate")
    @ApiOperation(value = "校验重复")
    public BaseResult<Object> checkDuplicate(@RequestBody SysRegisterVo sysRegisterVo) {
        return sysRegisterService.checkDuplicate(sysRegisterVo);
    }
    @PostMapping("doRegister")
    @ApiOperation(value = "注册")
    @SysLog(value = "用户注册-邀请注册", logType = LogEnumType.INSERT)
    public BaseResult<Object> register(@Valid @RequestBody SysRegisterVo sysRegisterVo) {
        return sysRegisterService.register(sysRegisterVo);
    }

    @PostMapping("checkValid/{id}")
    @ApiOperation(value = "校验链接是否有效", notes = "如果Valid=true代表有效，false代表过期")
    public BaseResult<SysRegisterExpireRespVo> checkValid(@PathVariable Long id) {
        return BaseResult.ofSuccess(sysRegisterService.checkValid(id));
    }

    @PostMapping("bind")
    @ApiOperation(value = "绑定")
    @SysLog(value = "用户注册-绑定组织", logType = LogEnumType.INSERT)
    public BaseResult<Object> bind(@Valid @RequestBody SysRegisterBindVo sysRegisterBindVo) {
        return sysRegisterService.bind(sysRegisterBindVo);
    }

    @GetMapping("getDeptList/{id}")
    @ApiOperation(value = "部门下拉选择")
    public BaseResult<List<DownListVo>> getDeptList(@PathVariable Long id) {
        return sysRegisterService.getDeptList(id);
    }

    @GetMapping("getPostList/{deptId}")
    @ApiOperation(value = "岗位下拉选择")
    public BaseResult<List<DownListVo>> getPostList(@PathVariable Long deptId) {
        return sysRegisterService.getPostList(deptId);
    }

    @GetMapping("getImmediateLeader/{id}")
    @ApiOperation(value = "直属主管下拉选择")
    public BaseResult<List<DownListVo>> getImmediateLeader(@PathVariable Long id) {
        return sysRegisterService.getImmediateLeader(id);
    }
}
