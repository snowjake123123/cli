package com.huake.erp.user.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.app.SysAccountAppService;
import com.huake.erp.user.vo.req.app.SwitchAccountUserReqVo;
import com.huake.erp.user.vo.resp.app.SwitchAccountUserVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * APP端账号管理 - 切换账号（检查登录）
 *
 * @author codebuddy
 * @since 2026-05-15
 */
@Slf4j
@Api(tags = "APP端账号管理-切换账号")
@RestController
@RequestMapping(ApiUrlConstant.APP + "account/")
public class SysAccountAppController {

    @Resource
    private SysAccountAppService sysAccountAppService;

    /**
     * 分页查询当前用户授权范围内可切换的用户列表
     * <p>
     * 用于APP端"我的"页面切换账号功能，返回当前用户数据权限范围内的用户列表，
     * 用户可选择其中一人进行检查登录（切换账号查看）。
     * 支持按姓名、英文名、部门、岗位搜索，支持分页。
     * </p>
     *
     * @param reqVo 查询参数（含keyword、deptIds、postIds、分页）
     * @return 可切换用户分页列表
     */
    @PostMapping("switch/users")
    @ApiOperation(value = "查询可切换用户列表", notes = "分页返回当前用户授权范围内可切换的用户列表，支持按姓名、英文名、部门、岗位搜索")
    public BaseResult<Page<SwitchAccountUserVo>> getSwitchUsers(@RequestBody SwitchAccountUserReqVo reqVo) {
        return sysAccountAppService.getSwitchUsers(reqVo);
    }
}
