package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;

import java.util.List;
import java.util.Map;

/**
 * 同事务成本补修完成通知，仅在提交之后输出对象结果。
 *
 * @param taskId    持久化任务ID
 * @param items     对象明细
 * @param elapsedMs 事务提交前页处理耗时毫秒，不含提交及提交后监听器
 * @param phaseElapsedMs 取证read、规划plan、执行验后executeVerify、审计及游标落库auditPersist的分段毫秒数
 * @author kimi0614
 * @since 2026-10-15
 */
public record MigrationCostRepairCompletedEvent(Long taskId, List<InventoryRepairItemRespDto> items, long elapsedMs,
                                                Map<String, Long> phaseElapsedMs) {
}
