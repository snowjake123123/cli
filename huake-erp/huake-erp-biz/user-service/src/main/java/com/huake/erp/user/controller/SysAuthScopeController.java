package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.resp.SysAuthUserAndDeptVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 用户权限范围
 *
 * @author xiaokang
 * @since 2023-12-13
 */
@RestController
@Api(tags = "用户权限范围")
@RequestMapping(ApiUrlConstant.USER + "auth")
public class SysAuthScopeController {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;


    /**
     * 获取用户和部门权限范围
     */
    @ApiOperation(value = "用户权限范围")
    @GetMapping("get")
    public BaseResult<SysAuthUserAndDeptVo> getUserAndDeptScope() {
        return BaseResult.ofSuccess(roleDataPermissionService.getUserAndDeptScope());
    }

}

