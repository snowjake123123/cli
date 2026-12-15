package com.huake.erp.security.service;

import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.model.base.msg.AuthErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 登录、切换身份和存量令牌统一检查数据库冻结状态，不信任登录缓存中的旧租户状态。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
public class TenantRemovalLoginGuard {
    /**
     * 登录时读取主库当前状态，不使用租户缓存。
     */
    private final JdbcTemplate jdbc;
    /**
     * 启用清理后，即使误恢复启用标志也拒绝存在任务的租户。
     */
    private final boolean enabled;

    public TenantRemovalLoginGuard(JdbcTemplate jdbc, @Value("${tenant.remove.enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.enabled = enabled;
    }

    /**
     * 调用方事务内持有共享行锁，和提交清理任务时的禁用操作串行。
     */
    public void check(Long tenantId) {
        if (tenantId == null) {
            throw new AccountException(AuthErrorCode.E10019);
        }
        List<Map<String, Object>> tenants = jdbc.queryForList(
                "SELECT is_enabled,delete_flag FROM sys_tenant WHERE tenant_id=? LOCK IN SHARE MODE", tenantId);
        if (enabled) {
            Integer tasks = jdbc.queryForObject("SELECT COUNT(*) FROM sys_tenant_remove_job WHERE tenant_id=?", Integer.class, tenantId);
            if (tasks != null && tasks > 0) {
                throw new AccountException(AuthErrorCode.TENANT_REMOVING);
            }
        }
        if (tenants.isEmpty() || ((Number) tenants.get(0).get("delete_flag")).intValue() != 0
                || ((Number) tenants.get(0).get("is_enabled")).intValue() != 0) {
            throw new AccountException(AuthErrorCode.E10019);
        }
    }
}
