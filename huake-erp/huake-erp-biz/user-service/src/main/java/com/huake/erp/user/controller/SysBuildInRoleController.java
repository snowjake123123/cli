package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysBuildInRole;
import com.huake.erp.user.service.SysBuildInRoleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;


/**
 * 内置角色菜单信息
 *
 * @author xiaokang
 * @since 2023-11-09
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "build/in/role")
@Api(tags = "内置角色菜单信息")
public class SysBuildInRoleController {

    /**
     * 服务对象
     */
    @Resource
    private SysBuildInRoleService buildInRoleService;


    /**
     * 查询全部内置角色
     */
    @GetMapping(value = "getAllBuildInRole")
    @ApiOperation(value = "查询全部内置角色", notes = "查询全部内置角色")
    public BaseResult<List<SysBuildInRole>> getAllBuildInRole() {
        return buildInRoleService.getAllBuildInRole();
    }


    @PostMapping("initRegisterDefaultOrgRoleAndPermission")
    @ApiOperation(value = "初始化注册用户的默认组织角色和权限")
    public BaseResult<Object> initRegisterDefaultOrgRoleAndPermission(@RequestParam(required = false) Long orgId,
                                                                      @RequestParam(required = false) Long tenantId) {
        buildInRoleService.initRegisterDefaultOrgRoleAndPermission(orgId, tenantId);
        return BaseResult.ofSuccess();
    }

    @PostMapping("initTrialDefaultOrgRoleAndPermission")
    @ApiOperation(value = "初始化试用用户的默认组织角色和权限")
    public BaseResult<Object> initTrialDefaultOrgRoleAndPermission() {
        buildInRoleService.initTrialDefaultOrgRoleAndPermission();
        return BaseResult.ofSuccess();
    }
}

