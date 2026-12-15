package com.huake.erp.tenantremove.core;

import java.util.List;

/**
 * 服务端根据元数据和已审阅归属规则生成的不可变表计划。
 *
 * @param name           已通过标识符校验的实际表名
 * @param predicate      服务端生成且固化的归属条件
 * @param keys           真实主键列；仅已审阅的无主键历史表为空
 * @param keyTypes       按主键列顺序保存 JDBC 绑定类型
 * @param payloadColumns 外部资源回收所需定位列
 * @author sunxk
 * @since 2026-11-05
 */
public record TenantRemoveTable(String name, String predicate, List<String> keys, List<Integer> keyTypes,
                                List<String> payloadColumns) {
}
