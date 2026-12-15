package com.huake.erp.system.util;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.CurrUserInfoRespVo;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-28
 */
public final class SystemConfigCache {

    private static final IService<SysUserService> SYS_USER_SERVICE = SpringUtil.getBean("sysUserService");

    private static final Map<Long, Map<String, SysDecimalRespVo>> CONFIG_CACHE = new ConcurrentHashMap<>();

    private SystemConfigCache() {
    }

    public static SysDecimalRespVo getConfig(String key) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        Map<String, SysDecimalRespVo> orgCache = CONFIG_CACHE.computeIfAbsent(orgId, k -> new ConcurrentHashMap<>());
        SysDecimalRespVo value = orgCache.get(key);
        if (value == null) {
            // 查询数据库
            value = loadFromDatabase();
            if (Objects.isNull(value)) {
                value = new SysDecimalRespVo();
            }
            orgCache.put(key, value);
        }
        return value;
    }

    private static SysDecimalRespVo loadFromDatabase() {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 根据类型查询系统设置中的小数点设置
        List<String> sysParamList = List.of(SysParamKeyEnum.DECIMAL_DIGIT.getParamKey(),
                SysParamKeyEnum.DECIMAL_RULE_TYPE.getParamKey(),
                SysParamKeyEnum.ZERO_SWITCH.getParamKey());

        return ReflectUtil.invoke(SYS_USER_SERVICE, "getByParamKeyInfo", sysParamList, new CurrUserInfoRespVo(), user);
    }

    public static void refreshCache() {
        CONFIG_CACHE.clear();
    }

    public static String getParam(String key) {
        SysParamSettingService sysParamSettingService = SpringUtil.getBean(SysParamSettingService.class);
        try {
            SysParamSetting setting = sysParamSettingService.getParamSettingValue(key);
            return setting != null ? setting.getParamValue() : null;
        } catch (Exception e) {
            // 配置不存在时返回 null
            return null;
        }
    }

}
