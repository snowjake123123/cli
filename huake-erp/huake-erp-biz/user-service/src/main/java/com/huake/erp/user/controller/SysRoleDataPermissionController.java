package com.huake.erp.user.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * 数据权限范围控制器
 *
 * @author 杨海生
 * @date 2025-07-15
 */
@RestController
@Api(tags = "数据权限范围")
@RequestMapping("/user/role-data-permission")
public class SysRoleDataPermissionController {

    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;

    /**
     * 查询当前人的数据权限范围
     * PS：返回空说明无权限  返回最大权限标识0 最大权限说明不受权限控制
     *
     * @return 该用户在该菜单下的权限范围
     */
    @ApiOperation(value = "查询当前人的数据权限范围")
    @GetMapping("getCurrentUserAuthScopeUserIds")
    public BaseResult<Set<Long>> getCurrentUserAuthScopeUserIds() {
        return BaseResult.ofSuccess(sysRoleDataPermissionService.getCurrentUserAuthScopeUserIds(SecurityUtil.getUser()));
    }

    /**
     * 判断当前登录人是否含有全部数据权限的角色或当前菜单是否含有是全部例外权限
     *
     * @return 判断当前登录人是否含有全部数据权限的角色或当前菜单是否含有是全部例外权限
     */
    @ApiOperation(value = "判断当前登录人是否含有全部数据权限的角色或当前菜单是否含有是全部例外权限")
    @GetMapping("judgeContainAllDataPermission")
    public BaseResult<Boolean> judgeContainAllDataPermission(HttpServletRequest servletRequest) {
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(sysRoleDataPermissionService.judgeContainAllDataPermission(user, menuKey));
    }
}
