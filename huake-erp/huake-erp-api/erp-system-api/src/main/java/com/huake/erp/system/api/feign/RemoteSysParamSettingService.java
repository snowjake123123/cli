package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 系统参数设置远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@FeignClient(contextId = "remoteSysParamSettingService", value = ServiceNameConstants.SYSTEM_SERVICE, path = ApiUrlConstant.SYSTEM + "param")
public interface RemoteSysParamSettingService {

    /**
     * 获取Boolean 数据 默认返回 false 适用于特定场合 请谨慎使用
     *
     * @param paramKey 参数key
     * @param orgId    组织id
     * @return 返回数据
     */
    @IgnoreAuth
    @GetMapping("getBooleanValue")
    BaseResult<Boolean> getBooleanValue(@RequestParam("paramKey") SysParamKeyEnum paramKey, @RequestParam("orgId") Long orgId);

    @IgnoreAuth
    @GetMapping("getByKeyAndOrg")
    BaseResult<SysParamSetting> getParamValueByKeyAndOrg(@RequestParam("paramKey") String paramKey, @RequestParam("orgId") Long orgId, @RequestParam("tenantId") Long tenantId);

    /**
     * 查询该组织当前参数的设置项 如果未设置 返回默认设置
     *
     * @param paramKey 设置项key
     * @param orgId    组织id
     * @return #{@link SysParamSetting}
     */
    @IgnoreAuth
    @GetMapping("getParamValueByOrg")
    BaseResult<SysParamSetting> getParamValueByKeyAndOrg(@RequestParam("paramKey") String paramKey, @RequestParam("orgId") Long orgId);

}
