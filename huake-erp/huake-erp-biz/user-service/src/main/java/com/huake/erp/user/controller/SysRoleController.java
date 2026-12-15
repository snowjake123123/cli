package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.GroupCountVo;
import com.huake.erp.model.system.vo.req.SysRoleAuthVo;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleMenuDataPermission;
import com.huake.erp.user.service.SysRoleMenuDataPermissionService;
import com.huake.erp.user.service.SysRoleMenuService;
import com.huake.erp.user.service.SysRoleService;
import com.huake.erp.user.vo.req.SysRoleReqVo;
import com.huake.erp.user.vo.req.SysRoleUpsertVo;
import com.huake.erp.user.vo.req.SysRoleUserVo;
import com.huake.erp.user.vo.resp.SysRoleMenuForSetting;
import com.huake.erp.user.vo.resp.SysRoleVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;


/**
 * 角色信息表(SysRole)表控制层
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "role")
@Api(tags = "角色管理")
public class SysRoleController {

    /**
     * 服务对象
     */
    @Resource
    private SysRoleService sysRoleService;

    @Resource
    private SysRoleMenuDataPermissionService roleMenuDataPermissionService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;

    /**
     * 查询角色下用户数量
     *
     * @param roleIds 角色id集合
     * @return 所有数据
     */
    @PostMapping(value = "userCount")
    @ApiOperation(value = "查询角色列表")
    public BaseResult<List<GroupCountVo>> userCount(@RequestBody List<Long> roleIds) {
        return BaseResult.ofSuccess(sysRoleService.userCount(roleIds));
    }

    /**
     * 查询角色列表
     *
     * @param pageVo 查询实体
     * @return 所有数据
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "查询角色列表")
    public BaseResult<Page<SysRoleVo>> list(@RequestBody SysRoleReqVo pageVo) {
        return BaseResult.ofSuccess(sysRoleService.listRole(pageVo));
    }


    /**
     * 查询组织的角色列表
     *
     * @return 组织机构列表
     */
    @PostMapping("roleByOrgId")
    @ApiOperation(value = "查询组织的角色列表")
    public BaseResult<List<SysRole>> queryRoleByCurOrgId(@RequestParam(value = "orgId", required = false) Long orgId) {
        return BaseResult.ofSuccess(sysRoleService.queryRoleByCurOrgId(orgId, null));
    }

    @PostMapping("roleByDeptId")
    @ApiOperation(value = "查询部门的角色列表")
    public BaseResult<List<SysRole>> queryRoleByDeptId(@RequestBody SysRoleReqVo pageVo) {
        return BaseResult.ofSuccess(sysRoleService.queryRoleByCurOrgId(pageVo.getOrgId(), pageVo));
    }

    /**
     * 查询角色详情
     *
     * @param roleId 主键
     * @return 单条数据
     */
    @PostMapping("detail/{roleId}")
    @ApiOperation(value = "查询角色详情", notes = "roleId")
    public BaseResult<SysRoleVo> getDetail(@PathVariable Long roleId) {
        return BaseResult.ofSuccess(sysRoleService.getDetail(roleId));
    }


    /**
     * 保存角色
     *
     * @param sysRole 实体对象
     * @return 新增结果
     */
    @PostMapping(value = "save")
    @ApiOperation(value = "保存角色", notes = "sysRole")
    @SysLog(value = "保存角色", logType = LogEnumType.INSERT)
    public BaseResult<SysRoleVo> save(@Validated @RequestBody SysRoleUpsertVo sysRole) {
        return BaseResult.ofSuccess(sysRoleService.saveRole(sysRole));
    }


    /**
     * 修改角色内置角色
     */
    @GetMapping(value = "changeBuildInRole/{roleId}/{buildInRoleId}")
    @ApiOperation(value = "修改角色内置角色", notes = "修改角色内置角色")
    public BaseResult<Boolean> changeBuildInRole(@PathVariable("roleId") Long roleId,
                                                 @PathVariable("buildInRoleId") Long buildInRoleId) {
        return sysRoleService.changeBuildInRole(roleId, buildInRoleId);
    }

    /**
     * 删除角色
     *
     * @param idList 主键结合
     * @return 删除结果
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除角色", notes = "idList")
    @SysLog(value = "删除角色", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return BaseResult.ofSuccess(sysRoleService.deleteRole(idList));
    }

    /**
     * 启用禁用校验
     */
    @PostMapping(value = "checkDisable")
    @ApiOperation(value = "启用禁用校验")
    @SysLog(value = "启用禁用校验", logType = LogEnumType.QUERY)
    public BaseResult<Integer> checkDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysRoleService.checkDisable(reqVo);
    }

    /**
     * 启用禁用角色
     */

    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用|禁用角色", notes = "EnableOrDisableReqVo")
    @SysLog(value = "启用|禁用角色", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysRoleService.enableOrDisable(reqVo);
    }

    /**
     * 角色关联用户操作
     *
     * @param userVo 角色与用户关联
     * @return obj
     */
    @PostMapping(value = "addUser")
    @ApiOperation(value = "角色关联用户", notes = "SysRoleUserVo")
    @SysLog(value = "角色关联用户", logType = LogEnumType.INSERT)
    public BaseResult<Integer> relationUserRole(@Validated @RequestBody SysRoleUserVo userVo) {
        return BaseResult.ofSuccess(sysRoleService.relationUserRole(userVo));
    }


    /**
     * 查询角色授权信息
     */
    @GetMapping(value = "roleMenu/{roleId}")
    @ApiOperation(value = "查询角色授权", notes = "区分显示，用于角色授权")
    public BaseResult<SysRoleMenuForSetting> listRoleMenu(@PathVariable(name = "roleId") Long roleId) {
        return BaseResult.ofSuccess(sysRoleService.listRoleMenu(roleId));
    }


    /**
     * 查询角色授权信息
     */
    @GetMapping(value = "roleMenu/{roleId}/permission/{menuId}")
    @ApiOperation(value = "查询角色菜单授权")
    public BaseResult<SysRoleMenuDataPermission> getByRoleIdAndMenuId(@PathVariable(name = "roleId") Long roleId,
                                                                      @PathVariable(name = "menuId") Long menuId) {
        return BaseResult.ofSuccess(roleMenuDataPermissionService.getByRoleIdAndMenuId(roleId, menuId));
    }

    /**
     * 保存角色授权信息
     */
    @PostMapping(value = "saveRoleMenu")
    @ApiOperation(value = "保存角色授权", notes = "saveRoleMenu")
    @SysLog(value = "保存角色授权", logType = LogEnumType.INSERT)
    public BaseResult<Integer> saveRoleMenu(@Validated @RequestBody SysRoleAuthVo roleAuthVo) {
        return sysRoleService.saveRoleMenu(roleAuthVo);
    }

    /**
     * 保存角色菜单授权信息
     */
    @PostMapping(value = "saveRoleMenu/permission")
    @ApiOperation(value = "保存角色菜单授权信息", notes = "saveRoleMenu")
    @SysLog(value = "保存角色菜单授权信息", logType = LogEnumType.UPDATE)
    public BaseResult<SysRoleMenuDataPermission> saveRoleMenuPermission(@Validated @RequestBody SysRoleMenuDataPermission menuDataPermission) {
        return roleMenuDataPermissionService.saveRoleMenuPermission(menuDataPermission);
    }

    /**
     * 判断角色是否关联BOM菜单
     */
    @GetMapping(value = "exists/bom/menu")
    @ApiOperation(value = "判断角色是否关联BOM菜单", notes = "判断角色是否关联BOM菜单")
    public BaseResult<Boolean> existsBomMenu() {
        return BaseResult.ofSuccess(sysRoleMenuService.existsBomMenu());
    }

}

