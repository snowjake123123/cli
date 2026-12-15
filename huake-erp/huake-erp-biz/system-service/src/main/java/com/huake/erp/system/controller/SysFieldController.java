package com.huake.erp.system.controller;


import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysOrgSchemeField;
import com.huake.erp.model.system.entity.SysUserConfigColumn;
import com.huake.erp.model.system.vo.req.SysOrgFieldUpdateVo;
import com.huake.erp.model.system.vo.req.SysRoleFieldSaveReq;
import com.huake.erp.model.system.vo.resp.SysFieldModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeVo;
import com.huake.erp.model.system.vo.resp.SysOrgFieldSchemeVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysOrgFieldService;
import com.huake.erp.system.service.SysOrgSchemeFieldService;
import com.huake.erp.system.service.SysUserConfigColumnService;
import com.huake.erp.user.service.SysRoleFieldService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * 菜单-字段配置 管理
 *
 * @author wangkai
 * @since 2023-06-28
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "field")
@Api(tags = "字段配置 管理")
public class SysFieldController {
    @Resource
    private SysOrgFieldService sysOrgFieldService;
    @Resource
    private SysRoleFieldService sysRoleFieldService;
    @Resource
    private SysUserConfigColumnService sysUserConfigColumnService;
    @Resource
    private SysOrgSchemeFieldService sysOrgSchemeFieldService;
    @Resource
    private HttpServletRequest servletRequest;

    @PostMapping(value = "{billId}")
    @ApiOperation(value = "全局字段-查询")
    public BaseResult<List<SysFieldModuleVo>> list(@PathVariable("billId") Long billId) {
        return BaseResult.ofSuccess(sysOrgFieldService.list(billId));
    }

    @PostMapping(value = "/update")
    @ApiOperation(value = "全局字段-更新")
    @SysLog(value = "全局字段-更新", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody SysOrgFieldUpdateVo req) {
        return BaseResult.ofSuccess(sysOrgFieldService.updateStatus(req));
    }

    @PostMapping(value = "org/{menuId}")
    @ApiOperation(value = "全局方案-查询")
    public BaseResult<List<SysOrgFieldSchemeVo>> listOrgScheme(@PathVariable("menuId") Long menuId) {
        return BaseResult.ofSuccess(sysOrgSchemeFieldService.listField(menuId));
    }

    @PostMapping(value = "org/show")
    @ApiOperation(value = "全局方案-更新显示隐藏")
    @SysLog(value = "全局方案-更新显示隐藏", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateOrgScheme(@RequestBody SysOrgSchemeField field) {
        return BaseResult.ofSuccess(sysOrgSchemeFieldService.updateShow(field));
    }

    @PostMapping(value = "org/sort")
    @ApiOperation(value = "全局方案-更新排序")
    @SysLog(value = "全局方案-更新排序", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateOrgScheme(@RequestBody List<Long> idList) {
        return BaseResult.ofSuccess(sysOrgSchemeFieldService.updateSort(idList));
    }

    /**
     * 字段权限-查询角色的配置
     *
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 结果
     */
    @PostMapping(value = "role/{roleId}/{menuId}")
    @ApiOperation(value = "字段权限-查询角色的配置", notes = "字段权限-查询角色的配置")
    public BaseResult<List<SysFieldSchemeVo>> listRoleField(@PathVariable("roleId") Long roleId,
                                                            @PathVariable("menuId") Long menuId) {
        return BaseResult.ofSuccess(sysRoleFieldService.listRoleField(roleId, menuId));
    }

    /**
     * 字段权限-保存角色字段权限
     *
     * @param req 保存入参
     * @return 结果
     */
    @PostMapping(value = "role/save")
    @ApiOperation(value = "字段权限-保存角色配置", notes = "字段权限-保存角色配置")
    @SysLog(value = "字段权限-保存角色配置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> saveRoleField(@RequestBody @Valid SysRoleFieldSaveReq req) {
        return sysRoleFieldService.save(req);
    }

    /**
     * 查询用户在指定方案的填写字段
     *
     * @return 结果
     */
    @PostMapping(value = "user/write")
    @ApiOperation(value = "字段权限-查询用户在指定方案的填写字段", notes = "新增/修改页面")
    public BaseResult<List<SysFieldSchemeModuleVo>> listUserSchemeField() {
        return BaseResult.ofSuccess(sysRoleFieldService.listWriteField(servletRequest));
    }

    /**
     * 查询用户在指定方案的查看字段
     *
     * @return 结果
     */
    @PostMapping(value = "user/read")
    @ApiOperation(value = "字段权限-查询用户在指定方案的查看字段", notes = "详情页面")
    public BaseResult<SysFieldSchemeVo> listUserSchemeField(String schemeCode) {
        return BaseResult.ofSuccess(sysRoleFieldService.listUserSchemeField(schemeCode, servletRequest));
    }

    @PostMapping(value = "user/config")
    @ApiOperation(value = "用户个性化-查询列配置", notes = "用户个性化-查询列配置")
    public BaseResult<List<SysUserConfigColumn>> listUserConfigColumns() {
        String menuId = servletRequest.getHeader(CommonConstants.MENU_KEY);
        if (CharSequenceUtil.isBlank(menuId)) {
            throw new ServiceException(AdminErrorCode.E16691);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(sysUserConfigColumnService.listUserConfig(user.getOrgId(), user.getUserId(), Long.valueOf(menuId)));
    }

    /**
     * 用户个性化-保存列配置
     *
     * @param list 配置数据
     */
    @PostMapping(value = "user/config/save")
    @ApiOperation(value = "用户个性化-保存列配置", notes = "用户个性化-保存列配置")
    @SysLog(value = "用户个性化-保存列配置", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@RequestBody List<SysUserConfigColumn> list) {
        sysUserConfigColumnService.saveColumns(list, servletRequest);
        return BaseResult.ofSuccess();
    }
}

