package com.huake.erp.model.base.constants;

/**
 * 系统参数 redis key
 *
 * @author xiaokang
 * @since 2023-07-20
 */
public final class SysParamCachePrefix {


    private SysParamCachePrefix() {
    }

    /**
     * 说明：系统参数
     * 示例：{tenantId}:sys_param:{orgId}
     * 存储结构：hash
     * 内容：<{paramKey},{paramValue}>
     */
    public static final String SYS_PARAM_SETTING = "%s:sys_param:%s";

    /**
     * 组装系统参数 key
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return key
     */
    public static String buildSysParamKey(Long tenantId, Long orgId) {
        return String.format(SYS_PARAM_SETTING, tenantId, orgId);
    }


}
