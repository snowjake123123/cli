package com.huake.erp.system.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.resp.SysModuleParamSettingVo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.vo.req.SysParamSettingSetReqVo;
import com.huake.erp.system.vo.req.WmsTransitDisableCheckReqVo;
import com.huake.erp.system.vo.resp.WmsTransitDisableCheckRespVo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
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
import java.util.List;

/**
 * 系统自定义参数(SysParamSetting)表控制层
 *
 * @author sunxk
 * @since 2023-04-01
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "param")
@Api(tags = "系统自定义参数")
public class SysParamSettingController {

    @Resource
    private SysParamSettingService sysParamSettingService;

    @GetMapping("module/list")
    @ApiOperation(value = "查版本控制的模块")
    public BaseResult<List<CurrUserMenuRespVo>> getModuleList() {
        return this.sysParamSettingService.getModuleList();
    }

    /**
     * 查询自定义参数
     *
     * @param moduleId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{moduleId}")
    @ApiOperation(value = "查询自定义参数")
    public BaseResult<List<SysModuleParamSettingVo>> getByModuleId(@PathVariable("moduleId") Long moduleId) {
        return this.sysParamSettingService.getListByModuleId(moduleId);
    }

    /**
     * 设置系统参数
     *
     * @param request 系统参数请求
     * @return 新增结果
     */
    @PostMapping(value = "set")
    @ApiOperation(value = "设置系统参数")
    @SysLog(value = "设置系统参数", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> setValue(@Validated @RequestBody SysParamSettingSetReqVo request) {
        return this.sysParamSettingService.setValue(request);
    }


    /**
     * 设置系统参数
     *
     * @param paramKey 系统参数key
     * @return 新增结果
     */
    @GetMapping(value = "get")
    @ApiOperation(value = "查询系统参数")
    public BaseResult<SysParamSetting> getValue(@RequestParam("paramKey") String paramKey) {
        return this.sysParamSettingService.getParamValue(paramKey);
    }

    /**
     * 获取Boolean 数据 默认返回 false 适用于特定场合 请谨慎使用
     *
     * @param paramKey 参数key
     * @param orgId    组织id
     * @return 返回数据
     */
    @IgnoreAuth
    @GetMapping(value = "getBooleanValue")
    @ApiOperation(value = "获取Boolean 数据")
    public BaseResult<Boolean> getBooleanValue(@RequestParam("paramKey") SysParamKeyEnum paramKey, @RequestParam("orgId") Long orgId) {
        return BaseResult.ofSuccess(this.sysParamSettingService.getBooleanValue(paramKey, orgId));
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return #{@link SysParamSetting}
     */
    @IgnoreAuth
    @GetMapping(value = "getByKeyAndOrg")
    @ApiOperation(value = "查询该组织当前参数的设置项")
    public BaseResult<SysParamSetting> getParamValueByKeyAndOrg(
            @RequestParam("paramKey") String paramKey,
            @RequestParam("orgId") Long orgId,
            @RequestParam("tenantId") Long tenantId) {
        return BaseResult.ofSuccess(this.sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId, tenantId));
    }

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @param orgId    组织id
     * @return #{@link SysParamSetting}
     */
    @IgnoreAuth
    @GetMapping(value = "getParamValueByOrg")
    @ApiOperation(value = "查询该组织当前参数的设置项")
    public BaseResult<SysParamSetting> getParamValueByKeyAndOrg(
            @RequestParam("paramKey") String paramKey,
            @RequestParam("orgId") Long orgId) {
        return BaseResult.ofSuccess(this.sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId));
    }

    /** ERP 在途关闭聚合检查。 */
    @PostMapping("wms/in-transit/disable/check")
    @ApiOperation(value = "检查在途库存是否可关闭")
    public BaseResult<WmsTransitDisableCheckRespVo> checkInTransitDisable(
            @Validated @RequestBody WmsTransitDisableCheckReqVo request) {
        return this.sysParamSettingService.checkInTransitDisable();
    }

}

