package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 历史迁移批次数据访问接口。
 *
 * <p>迁移批次是全租户、全组织的全局控制行，固定归属 {@code tenant_id=0/org_id=0}，
 * 不能按当前登录租户过滤，因此整个接口显式豁免租户拦截器；
 * 普通 WMS 业务 Mapper 的租户隔离不受影响。</p>
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface WmsMigrationBatchMapper extends BaseMapper<WmsMigrationBatch> {

    /**
     * 锁定并读取最早进入来源准备阶段的全局迁移批次。
     *
     * <p>历史批次初始化会回填全库旧业务表，同一时刻只能由一张全局迁移批次执行。
     * 同一批次的重复请求在锁后继续走幂等检查，其他批次必须在写入前阻断。</p>
     *
     * @return 最早活动批次 ID；没有活动批次时返回 {@code null}
     */
    Long selectGlobalInitializationAnchor();

    /**
     * 查询已经实际生成历史批次头的其他活动迁移批次。
     *
     * @param batchId 当前迁移批次 ID
     * @return 阻断当前初始化的批次 ID；不存在时返回 {@code null}
     */
    Long selectBlockingInitializedBatchId(@Param("batchId") Long batchId);

    /**
     * 查询超过保护时限且未封存的初始化残留批次。
     *
     * @param batchId 当前准备批次 ID
     * @return 可清理的残留批次 ID
     */
    List<Long> selectStaleInitializationBatchIds(@Param("batchId") Long batchId);

    /**
     * 将初始化残留批次标记为不可重试失败。
     *
     * @param batchId 迁移批次 ID
     * @param message 失败说明
     * @return 更新行数
     */
    int markInitializationStaleFailed(@Param("batchId") Long batchId, @Param("message") String message);

    /**
     * 按全局 prepare 操作号读取迁移批次。
     *
     * @param operationId prepare 稳定操作号
     * @return 已存在的迁移批次
     */
    WmsMigrationBatch selectGlobalByPrecheckOperationId(@Param("operationId") String operationId);

    /**
     * Read a migration batch with the complete migration-only column set.
     */
    WmsMigrationBatch selectMigrationBatchById(@Param("batchId") Long batchId);

    /**
     * 写入全租户全组织迁移总批次，显式固定范围为所有租户所有组织。
     *
     * @param batch 迁移批次
     * @return 写入行数
     */
    int insertGlobal(@Param("batch") WmsMigrationBatch batch);

    /**
     * 领取历史批次初始化执行权。
     *
     * @param batchId 迁移批次 ID
     * @return 成功领取时返回 1
     */
    int claimBatchInitialization(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的来源分片证据。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteSourceFragmentByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的成本分片证据。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteCostFragmentByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的迁移问题记录。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteMigrationIssueByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的单据产品行默认仓位初始化记录。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteDocumentPositionInitByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的租户组织执行分片。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteBatchScopeByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次回迁隔离区的检查点记录。
     *
     * <p>回迁检查点表仅通过 {@code fallback_id} 关联回迁批次，先按批次过滤回迁批次再删子表。</p>
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteFallbackCheckpointByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次回迁隔离区的事实分片记录。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteFallbackFragmentByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次回迁隔离区的问题记录。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteFallbackIssueByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次回迁隔离区的对象映射记录。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteFallbackObjectMapByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除指定迁移批次的回迁隔离区批次行。
     *
     * <p>必须在四张回迁子表清理之后执行，避免子表按 {@code fallback_id} 关联时批次行已被删除。</p>
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteFallbackBatchByBatchId(@Param("batchId") Long batchId);

    /**
     * 物理删除迁移批次行本身，废弃完成后批次不再保留任何本地痕迹。
     *
     * @param batchId 迁移批次 ID
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteMigrationBatchById(@Param("batchId") Long batchId);

    /**
     * 物理清空成本池表（TX-099）：无批次归属列，池为覆盖式 upsert 但旧批次独有维度行
     * 不会被后续批次覆盖，废弃时必须全量清空由下次重放重建。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllCostPools();

    /**
     * 物理清空成本层表（TX-099）：层为追加式，旧批次残留层（幽灵供给层）会被未来
     * FIFO 出库消费读到导致定价错乱，废弃时必须全量清空由下次重放重建。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllCostLayers();

    /**
     * 物理清空成本游标表（TX-099）：无批次归属列，废弃时全量清空由下次重放重建。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllCostCursors();

    /**
     * 物理清空成本会计期间表（TX-099）：期间由迁移重放 upsert 生成，废弃时全量
     * 清空由下次重放重建。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllCostPeriods();

    /**
     * 物理清空成本回放任务表（TX-099）：迁移控制面产物，废弃时全量清空。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllCostReplayTasks();

    /**
     * 物理清空出库成本调整表（TX-099）：迁移产物，废弃时全量清空。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllOutboundCostAdjustments();

    /**
     * 扫描成本自动续跑候选批次：execute 已受理（orchestration_status=3）的 FULL 批次且编排租约空闲。
     *
     * <p>WMS 检查点 18 完成后批次在 WMS 侧进入 COST_PENDING(7)，ERP 侧感知后自动发起成本回放；
     * 本查询只按本地编排状态过滤，远端真实状态由任务领取后再查 WMS 确认。</p>
     *
     * @param now 当前时间，用于排除租约未过期的批次
     * @return 候选批次列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsMigrationBatch> selectCostReplayCandidates(@Param("now") java.time.LocalDateTime now);

    /**
     * 成本自动续跑 CAS 领取：乐观锁版本与租约双条件，多实例部署下不重复回放。
     *
     * @param batchId    批次 ID
     * @param owner      领取实例标识
     * @param leaseUntil 租约截止时间
     * @param now        当前时间
     * @param version    领取时的乐观锁版本
     * @return 领取行数，1 表示领取成功
     */
    @InterceptorIgnore(tenantLine = "true")
    int claimCostReplay(@Param("batchId") Long batchId, @Param("owner") String owner,
                        @Param("leaseUntil") java.time.LocalDateTime leaseUntil,
                        @Param("now") java.time.LocalDateTime now, @Param("version") Long version);

    /**
     * 释放成本自动续跑租约，仅允许租约持有者本人释放。
     *
     * @param batchId 批次 ID
     * @param owner   领取实例标识
     * @return 释放行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int releaseCostReplayLease(@Param("batchId") Long batchId, @Param("owner") String owner);

}


