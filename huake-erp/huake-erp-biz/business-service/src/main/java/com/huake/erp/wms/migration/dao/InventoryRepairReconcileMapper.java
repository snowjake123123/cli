package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.model.InventoryRepairReconcileAudit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 认证根任务后批量核对及CAS收尾，跨租户范围仅来自原主任务子任务关系。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface InventoryRepairReconcileMapper {
    /**
     * 聚合已授权任务的对象和页摘要，保留审计身份错误证据。
     *
     * @param taskIds 已授权且有界的原任务ID集合
     * @return 按任务和步骤分组的统计
     */
    List<InventoryRepairReconcileAudit> selectAuditStats(@Param("taskIds") List<Long> taskIds);

    /**
     * 批量读取关闭管理证明，保留损坏记录供上层拒绝。
     *
     * @param rootIds 原根任务ID
     * @return 原管理审计
     */
    List<InventoryRepairItem> selectClosureProofs(@Param("rootIds") List<Long> rootIds);

    /**
     * 有界批量读取关闭根及全部关联任务。
     *
     * @param rootIds 原关闭根ID
     * @return 最多20001条原任务，上层超限拒绝
     */
    List<InventoryRepairTask> selectClosureTasks(@Param("rootIds") List<Long> rootIds);

    /**
     * 同一SQL批量收尾且完整匹配核对前像，调用方以影响行数验证全部命中。
     *
     * @param tasks      原活动任务快照
     * @param operatorId 当前认证操作者
     * @return 实际收尾任务数
     */
    int closeTasks(@Param("tasks") List<InventoryRepairTask> tasks, @Param("operatorId") Long operatorId);
}
