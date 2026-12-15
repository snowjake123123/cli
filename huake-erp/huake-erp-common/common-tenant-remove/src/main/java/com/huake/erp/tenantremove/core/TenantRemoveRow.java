package com.huake.erp.tenantremove.core;

import java.util.List;

/**
 * 当前事务中的单批主键，仅用于参数绑定，不持久化逐行清单。
 *
 * @param keys    实际主键值，不能用于推断其他 SQL 所属租户
 * @author sunxk
 * @since 2026-11-05
 */
public record TenantRemoveRow(List<String> keys) {
}
