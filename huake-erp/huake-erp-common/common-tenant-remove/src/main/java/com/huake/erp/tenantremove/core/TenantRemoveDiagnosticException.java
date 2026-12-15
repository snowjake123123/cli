package com.huake.erp.tenantremove.core;

/**
 * 可向持有内部凭证的清理调用方返回的库表诊断，避免被统一异常处理覆盖。
 *
 * @author sunxk
 * @since 2026-11-06
 */
public final class TenantRemoveDiagnosticException extends IllegalStateException {
    /**
     * 异常序列化版本。
     */
    private static final long serialVersionUID = 1L;

    /**
     * 保存已包含实际数据库及表名的清理诊断。
     */
    public TenantRemoveDiagnosticException(String message) {
        super(message);
    }

    /**
     * 保留底层异常，便于定位已经完成事务回滚的数据库失败。
     */
    public TenantRemoveDiagnosticException(String message, Throwable cause) {
        super(message, cause);
    }
}
