package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import com.huake.erp.fms.internal.model.FmsInventoryDataWatermark;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存对账构建持久化映射。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Mapper
public interface FmsInventoryReconciliationBuildMapper extends BaseMapper<FmsInventoryReconciliationBuild> {

    FmsInventoryReconciliationBuild selectActive(@Param("tenantId") Long tenantId,
                                                 @Param("orgId") Long orgId,
                                                 @Param("activeBuildKey") String activeBuildKey);

    int updateStage(@Param("id") Long id, @Param("stage") Integer stage);

    int incrementProcessedCount(@Param("id") Long id, @Param("count") int count);

    int markReady(@Param("id") Long id, @Param("rowCount") long rowCount,
                  @Param("expireAt") LocalDateTime expireAt);

    int markFailed(@Param("id") Long id, @Param("errorCode") String errorCode,
                   @Param("errorMessage") String errorMessage);

    int expireActive(@Param("id") Long id);

    /**
     * 失效指定租户组织的活动库存对账构建，阻止旧本位币快照继续读取或发布。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @return 失效的构建数量
     */
    int invalidateActiveByOrg(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    int extendExportLease(@Param("id") Long id, @Param("expireAt") LocalDateTime expireAt);

    /**
     * 将全部租户中超时仍处于构建中的任务标记为失败。
     * 定时清理任务无线程用户上下文，且按设计跨租户执行，需忽略租户拦截。
     *
     * @param deadline 判定超时的时间界限
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int failTimedOutBuilding(@Param("deadline") LocalDateTime deadline);

    /**
     * 将全部租户中已过期的构建标记为失效。
     * 定时清理任务无线程用户上下文，且按设计跨租户执行，需忽略租户拦截。
     *
     * @param now 当前时间
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int expireReady(@Param("now") LocalDateTime now);

    /**
     * 查询全部租户中已到清理期限的构建批次。
     * 定时清理任务无线程用户上下文，且按设计跨租户执行，需忽略租户拦截。
     *
     * @param now 当前时间
     * @param limit 批次数量上限
     * @return 待清理的构建列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInventoryReconciliationBuild> selectCleanupBatch(@Param("now") LocalDateTime now,
                                                             @Param("limit") int limit);

    /**
     * 按租户、组织、主键元组删除已清理的构建。
     * SQL 已显式携带租户与组织条件，忽略租户拦截不影响隔离。
     *
     * @param builds 待删除的构建列表
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteCleanBuilds(@Param("builds") List<FmsInventoryReconciliationBuild> builds);

    FmsInventoryDataWatermark selectCostWatermark(@Param("orgId") Long orgId);

    FmsInventoryDataWatermark selectDimensionWatermark(@Param("orgId") Long orgId);
}
