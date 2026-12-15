package com.huake.erp.wms.migration.model;

/**
 * 历史迁移来源实际生成的库存动作身份。
 *
 * @param actionType 库存动作类型
 * @param actionKey  动作稳定键
 * @author kimi0614
 * @since 2026-09-17
 */
public record MigrationActionDescriptor(Integer actionType, String actionKey) {
}
