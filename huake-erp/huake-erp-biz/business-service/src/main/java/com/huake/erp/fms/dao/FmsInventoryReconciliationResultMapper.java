package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import com.huake.erp.fms.entity.FmsInventoryReconciliationResult;
import com.huake.erp.fms.internal.model.FmsInventoryCostAggregate;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsListVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存对账结果持久化映射。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Mapper
public interface FmsInventoryReconciliationResultMapper extends BaseMapper<FmsInventoryReconciliationResult> {

    int insertBatch(@Param("items") List<FmsInventoryReconciliationResult> items);

    int enrichMasterData(@Param("buildId") Long buildId, @Param("orgId") Long orgId);

    long countMissingMasterData(@Param("buildId") Long buildId, @Param("orgId") Long orgId);

    long countSkuProductConflicts(@Param("buildId") Long buildId, @Param("orgId") Long orgId);

    long countMissingAdjustmentBaselines(@Param("buildId") Long buildId, @Param("orgId") Long orgId,
                                         @Param("endTimeExclusive") LocalDateTime endTimeExclusive);

    long countOrphanCostDimensions(@Param("buildId") Long buildId, @Param("orgId") Long orgId,
                                   @Param("endTimeExclusive") LocalDateTime endTimeExclusive);

    Page<FmsInvReconciliationStatisticsListVo> selectResultPage(
            Page<FmsInvReconciliationStatisticsListVo> page,
            @Param("req") FmsInventoryReconciliationReqVo request,
            @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    FmsInvReconciliationStatisticsRespVo selectSummary(
            @Param("req") FmsInventoryReconciliationReqVo request,
            @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    List<FmsInvReconciliationStatisticsListVo> selectExportBatch(
            @Param("req") FmsInventoryReconciliationReqVo request,
            @Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
            @Param("offset") long offset, @Param("limit") int limit);

    long countResult(@Param("req") FmsInventoryReconciliationReqVo request,
                     @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    List<FmsInventoryCostAggregate> selectCostAggregates(
            @Param("orgId") Long orgId, @Param("startTime") LocalDateTime startTime,
            @Param("endTimeExclusive") LocalDateTime endTimeExclusive,
            @Param("skuPdIds") List<Long> skuPdIds);

    List<FmsInventoryReconciliationResult> selectBuildResults(@Param("buildId") Long buildId,
                                                              @Param("orgId") Long orgId);

    long countBuildResults(@Param("buildId") Long buildId, @Param("orgId") Long orgId);

    int updateAmountsBatch(@Param("items") List<FmsInventoryReconciliationResult> items);

    /**
     * 按租户、组织、构建元组分批删除对账结果。
     * 定时清理任务无线程用户上下文，且 SQL 已显式携带租户与组织条件，需忽略租户拦截。
     *
     * @param builds 待清理的构建列表
     * @param limit 单批删除数量上限
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteCleanupBatch(@Param("builds") List<FmsInventoryReconciliationBuild> builds,
                           @Param("limit") int limit);
}
