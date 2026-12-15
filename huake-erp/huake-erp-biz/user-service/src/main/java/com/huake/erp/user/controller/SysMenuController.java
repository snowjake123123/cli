package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.model.node.TreeNode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.service.SysMenuService;
import com.huake.erp.user.vo.resp.SysMenuPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 菜单管理
 *
 * @author xiaokang
 * @since 2022-11-08
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "menu")
@Api(tags = "菜单管理")
public class SysMenuController {
    /**
     * 服务对象
     */
    @Resource
    private SysMenuService sysMenuService;

    /**
     * 查询租户菜单权限
     *
     * @return 菜单
     */
    @GetMapping(value = "tenantMenuList")
    @ApiOperation(value = "查询租户菜单权限")
    public BaseResult<List<SysMenuPageVo>> getTenantMenuList() {
        return BaseResult.ofSuccess(this.sysMenuService.getTenantMenuList());
    }

    /**
     * 查询用户可配置的菜单
     *
     * @return 菜单
     */
    @GetMapping(value = "userMenuList")
    @ApiOperation(value = "查询用户可配置菜单")
    public BaseResult<List<SysMenuPageVo>> getUserMenuList() {
        return BaseResult.ofSuccess(this.sysMenuService.getUserMenuList());
    }

    /**
     * 分页查询所有数据
     *
     * @return 所有数据
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "菜单列表", notes = "菜单列表")
    public BaseResult<List<SysMenu>> list() {
        return sysMenuService.listMenu();
    }

    /**
     * 查询所有可配置字段方案的菜单
     *
     * @return 所有数据
     */
    @PostMapping(value = "list_for_scheme")
    @ApiOperation(value = "菜单列表", notes = "菜单列表")
    public BaseResult<List<SysMenu>> findAllListForScheme() {
        return sysMenuService.findAllListForScheme();
    }

    /**
     * 菜单列表
     *
     * @return
     */
    @GetMapping(value = "tree")
    @ApiOperation(value = "菜单树列表", notes = "list")
    public BaseResult<List<TreeNode>> tree() {
        return sysMenuService.getMenuTree();
    }


    /**
     * 通过主键查询单条数据
     *
     * @param menuId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{menuId}")
    @ApiOperation(value = "查询单个菜单", notes = "MenuId")
    public BaseResult<SysMenu> get(@PathVariable Long menuId) {
        return sysMenuService.getMenuById(menuId);
    }

}
