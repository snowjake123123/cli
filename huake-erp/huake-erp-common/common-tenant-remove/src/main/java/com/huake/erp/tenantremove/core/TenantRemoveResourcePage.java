package com.huake.erp.tenantremove.core;

import java.util.List;

/**
 * 外部回收清单采用数据库游标分页，禁止一次加载整个租户资源。
 *
 * @param resources  当前页资源定位信息，最多 500 条
 * @param nextCursor 下一页游标，后续请求原样传回
 * @param hasMore    是否还有下一页
 * @author sunxk
 * @since 2026-11-05
 */
public record TenantRemoveResourcePage(List<TenantRemoveResource> resources, String nextCursor, boolean hasMore) {
}
