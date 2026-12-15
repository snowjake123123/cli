package com.huake.erp.wms.migration.model;

/**
 * WMS永久取消原执行页后，供ERP收尾事务匹配原任务快照的证据。
 *
 * @param taskId        原执行子任务ID
 * @param taskDigest    封页前完整ERP任务快照摘要，包含租户组织、步骤和游标
 * @param receiptDigest WMS已提交取消回执的载荷摘要
 * @author kimi0614
 * @since 2026-10-16
 */
public record InventoryRepairPageClosure(Long taskId, String taskDigest, String receiptDigest) {
}
