package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysLoginLogReqVo;
import com.huake.erp.user.entity.SysLoginLog;
import com.huake.erp.user.service.SysLoginLogService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 登录日志(SysLoginLog)表控制层
 *
 * @author kimi
 * @since 2023-11-06
 */
@RestController
@Api(tags = "登录日志管理")
@RequestMapping(ApiUrlConstant.USER + "/sysLoginLog")
public class SysLoginLogController {
    /**
     * 服务对象
     */
    @Resource
    private SysLoginLogService sysLoginLogService;

    /**
     * 获取当前组织登录日志分页列表
     *
     * @param pageVO 查询条件
     * @return 当前组织登录日志分页列表
     */
    @ApiOperation(value = "获取当前组织登录日志分页列表")
    @PostMapping("/page")
    public BaseResult<Page<SysLoginLog>> selectOrgLogList(@RequestBody SysLoginLogReqVo pageVO) {
        return BaseResult.ofSuccess(sysLoginLogService.selectOrgLogList(pageVO));
    }
}

