package com.huake.erp.follower.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.service.FollowerChangeService;
import com.huake.erp.follower.service.FollowerConfigLogService;
import com.huake.erp.follower.service.FollowerConfigService;
import com.huake.erp.follower.vo.req.FollowerChangeReqVo;
import com.huake.erp.follower.vo.req.FollowerCheckReqVo;
import com.huake.erp.follower.vo.req.FollowerConfigLogPageReqVo;
import com.huake.erp.follower.vo.req.FollowerConfigSaveReqVo;
import com.huake.erp.follower.vo.resp.FollowerCheckRespVo;
import com.huake.erp.follower.vo.resp.FollowerConfigLogRespVo;
import com.huake.erp.follower.vo.resp.FollowerConfigRespVo;
import com.huake.erp.follower.vo.resp.FollowerScopeOptionRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 跟单配置控制器
 *
 * @author system
 * @since 2026-04-10
 */
@RestController
@RequestMapping(ApiUrlConstant.FOLLOWER + "config")
@Api(tags = "跟单配置管理")
public class FollowerConfigController {

    @Resource
    private FollowerConfigService followerConfigService;

    @Resource
    private FollowerConfigLogService followerConfigLogService;

    @Resource
    private FollowerChangeService followerChangeService;

    /**
     * 获取跟单配置（兼容旧调用，默认内销）
     */
    @GetMapping("/get")
    @ApiOperation("获取跟单配置")
    @SysLog(value = "获取跟单配置", logType = LogEnumType.QUERY)
    public BaseResult<FollowerConfigRespVo> getConfig() {
        return followerConfigService.getConfig();
    }

    /**
     * 根据订单类型获取跟单配置
     */
    @GetMapping("/getByOrderType")
    @ApiOperation("根据订单类型获取跟单配置")
    public BaseResult<FollowerConfigRespVo> getConfigByOrderType(@RequestParam("orderType") Integer orderType) {
        return followerConfigService.getFollowerConfigByOrderType(orderType);
    }

    /**
     * 从外销跟单配置同步到内销跟单配置
     */
    @PostMapping("/syncFromExport")
    @ApiOperation("从外销跟单配置同步到内销跟单配置")
    @SysLog(value = "同步外销跟单配置到内销", logType = LogEnumType.UPDATE)
    public BaseResult<Object> syncConfigFromExportToDomestic() {
        return followerConfigService.syncConfigFromExportToDomestic();
    }

    /**
     * 获取跟单范围选项
     *
     * @param orderType 订单类型：1-内销，2-出口
     */
    @GetMapping("/scopeOptions")
    @ApiOperation("获取跟单范围选项")
    @SysLog(value = "获取跟单范围选项", logType = LogEnumType.QUERY)
    public BaseResult<FollowerScopeOptionRespVo> getScopeOptions(
            @ApiParam("订单类型：1-内销，2-出口") @RequestParam(required = false, defaultValue = "1") Integer orderType) {
        return followerConfigService.getScopeOptions(orderType);
    }

    /**
     * 保存跟单配置
     */
    @PostMapping("/save")
    @ApiOperation("保存跟单配置")
    @SysLog(value = "保存跟单配置", logType = LogEnumType.INSERT)
    public BaseResult<Object> saveConfig(@RequestBody @Validated FollowerConfigSaveReqVo reqVo) {
        return followerConfigService.saveConfig(reqVo);
    }

    /**
     * 预校验配置(检查禁用人员)
     */
    @PostMapping("/check")
    @ApiOperation("预校验配置(检查禁用人员)")
    @SysLog(value = "预校验跟单配置", logType = LogEnumType.QUERY)
    public BaseResult<FollowerCheckRespVo> checkConfig(@RequestBody FollowerCheckReqVo reqVo) {
        return followerConfigService.checkConfig(reqVo);
    }

    /**
     * 分页查询配置修改记录
     */
    @PostMapping("/log/page")
    @ApiOperation("分页查询配置修改记录")
    @SysLog(value = "查询配置修改记录", logType = LogEnumType.QUERY)
    public BaseResult<IPage<FollowerConfigLogRespVo>> pageLog(@RequestBody @Validated FollowerConfigLogPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return followerConfigLogService.pageLog(reqVo, user.getOrgId());
    }

    /**
     * 变更跟单员
     * 同步修改销售订单与下游单据的跟单员字段为新跟单员
     */
    @PostMapping("/changeFollower")
    @ApiOperation("变更跟单员")
    @SysLog(value = "变更跟单员", logType = LogEnumType.UPDATE)
    public BaseResult<Object> changeFollower(@RequestBody @Validated FollowerChangeReqVo reqVo) {
        return followerChangeService.changeFollower(reqVo);
    }

    /**
     * 分页查询供货/采购配置修改记录
     */
    @PostMapping("/log/supply/page")
    @ApiOperation("分页查询供货/采购配置修改记录")
    @SysLog(value = "分页查询供货/采购配置修改记录", logType = LogEnumType.QUERY)
    public BaseResult<IPage<FollowerConfigLogRespVo>> pageSupplyLog(@RequestBody @Validated FollowerConfigLogPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return followerConfigLogService.pageSupplyLog(reqVo, user.getOrgId());
    }
}
