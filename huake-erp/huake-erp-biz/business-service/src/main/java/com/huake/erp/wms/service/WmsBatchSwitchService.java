package com.huake.erp.wms.service;

import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.system.service.SysParamSettingService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * WMS 批次管理开关读取服务。
 *
 * @author 杨海生
 * @since 2026-08-21
 */
@Service
public class WmsBatchSwitchService {

    private static final String BATCH_MANAGEMENT_PARAM_KEY = "IS_ENABLED_BATCH_MANAGEMENT";

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 查询当前组织是否启用批次管理。
     *
     * @return 是否启用批次管理
     */
    public boolean enabled() {
        SysParamSetting setting = sysParamSettingService.getParamSettingValue(BATCH_MANAGEMENT_PARAM_KEY);
        return setting != null && Boolean.parseBoolean(setting.getParamValue());
    }
}
