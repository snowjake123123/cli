package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;

import java.util.List;

/**
 * ERP 本地补修事务提交后的对象级结果。
 *
 * @param taskId    持久化任务主键
 * @param step      阶段
 * @param items     业务对象及前后值
 * @param elapsedMs 页处理耗时毫秒
 * @author kimi0614
 * @since 2026-10-15
 */
public record DocumentRepairCompletedEvent(Long taskId, int step, List<InventoryRepairItemRespDto> items,
                                           long elapsedMs) {
}
