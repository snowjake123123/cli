package com.huake.erp.security.contants;

import cn.hutool.core.collection.CollUtil;

import java.util.List;

/**
 * 系统常量
 *
 * @author kimi
 * @since 2023-08-12
 **/
public final class TenantAdminCons {
    public static final List<String> TENANT_ADMIN_PERMISSION = CollUtil.toList("admin:post:", "admin:user:",
            "admin:dept:", "user:org:", "admin:role:", "admin:permission:", "admin:baseData:", "admin:resetPwd");
    public static final List<String> TENANT_ADMIN_IGNORE_PERMISSION = CollUtil.toList("admin:user:auth", "admin:user:batch:update");

    private TenantAdminCons() {
    }
}
