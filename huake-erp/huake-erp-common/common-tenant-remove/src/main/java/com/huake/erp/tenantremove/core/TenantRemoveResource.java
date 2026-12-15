package com.huake.erp.tenantremove.core;

import java.util.List;
import java.util.Map;

/**
 * 外部回收清单：只保存定位所需的主键和路径，不返回业务正文。
 *
 * @param service    归属服务
 * @param table      资源记录所在业务表
 * @param hash       稳定资源清单标识
 * @param keys       实际业务主键
 * @param properties 仅受信回收执行器可读取的路径及会话定位信息
 * @author sunxk
 * @since 2026-11-05
 */
public record TenantRemoveResource(String service, String table, String hash, List<String> keys, Map<String, String> properties) {
}
