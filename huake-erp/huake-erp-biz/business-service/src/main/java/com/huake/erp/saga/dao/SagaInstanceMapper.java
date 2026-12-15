package com.huake.erp.saga.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.saga.entity.SagaInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Saga 实例数据访问。
 *
 * <p>复杂查询与 CAS 更新均声明在 XML，接口仅保留持久化契约，避免 Java 注解中嵌入
 * 多行状态机 SQL。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Mapper
public interface SagaInstanceMapper extends BaseMapper<SagaInstance> {

    /**
     * 当前读锁定同组织实例，重建与执行器领取互斥。
     *
     * @param id 原实例ID
     * @param orgId 当前组织
     * @return 当前实例
     */
    SagaInstance selectForRebuild(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 零本地事实实例以原状态、版本、租约CAS终止并释放活动键。
     *
     * @param saga 锁定后的原实例
     * @return 更新行数
     */
    int stopForRebuild(@Param("saga") SagaInstance saga);


    /**
     * 查询同组织尚未结束的业务 Saga。
     *
     * @param activeBusinessKey 业务门禁键
     * @param orgId 组织 ID
     * @return 活动实例；不存在返回 null
     */
    SagaInstance selectByActiveKey(@Param("activeBusinessKey") String activeBusinessKey,
                                      @Param("orgId") Long orgId);

    /**
     * 唯一键竞争后按当前读查询活动 Saga。
     *
     * @param activeBusinessKey 业务门禁键
     * @param orgId 组织 ID
     * @return 已由并发事务登记的活动实例；不存在返回 null
     */
    SagaInstance selectByActiveKeyCurrent(@Param("activeBusinessKey") String activeBusinessKey,
                                             @Param("orgId") Long orgId);

    /**
     * 批量查询活动业务 Saga。
     *
     * @param activeKeys 业务门禁键
     * @param orgId 组织 ID
     * @return 活动实例
     */
    List<SagaInstance> selectByActiveKeys(@Param("activeKeys") List<String> activeKeys,
                                             @Param("orgId") Long orgId);

    /**
     * 按业务根单聚合查询全部活动 Saga，供编辑、撤回和跨阶段门禁使用。
     *
     * @param businessType 业务类型
     * @param rootBusinessId 根单 ID
     * @param orgId 组织 ID
     * @return 活动 Saga
     */
    List<SagaInstance> selectActiveByBusinessRoot(@Param("businessType") Integer businessType,
                                                  @Param("rootBusinessId") Long rootBusinessId,
                                                  @Param("orgId") Long orgId);

    /**
     * 批量按业务根单聚合查询活动 Saga。
     *
     * @param businessType 业务类型
     * @param rootBusinessIds 根单 ID
     * @param orgId 组织 ID
     * @return 活动 Saga
     */
    List<SagaInstance> selectActiveByBusinessRoots(@Param("businessType") Integer businessType,
                                                   @Param("rootBusinessIds") List<Long> rootBusinessIds,
                                                   @Param("orgId") Long orgId);

    /**
     * 按业务根单查询活动 Saga，排除指定实例自身。
     *
     * <p>撤回类 Saga 执行中要清理下游单据，活动检查不能把当前实例当作拦截方。</p>
     *
     * @param businessType 业务单据类型
     * @param rootBusinessIds 根业务单据 ID 列表
     * @param orgId 组织 ID
     * @param excludeSagaId 需要排除的 Saga 实例 ID
     * @return 活动实例列表
     */
    List<SagaInstance> selectActiveByBusinessRootsExcludeId(@Param("businessType") Integer businessType,
                                                            @Param("rootBusinessIds") List<Long> rootBusinessIds,
                                                            @Param("orgId") Long orgId,
                                                            @Param("excludeSagaId") Long excludeSagaId);

    /**
     * 按业务根单查询活动 Saga，排除指定实例集合。
     *
     * <p>作废/关闭业务事务在同一事务内先登记 REVOKE 冲销 Saga 再清理下游拣配单，
     * 活动检查不能把本事务刚登记的实例当作拦截方。</p>
     *
     * @param businessType 业务单据类型
     * @param rootBusinessIds 根业务单据 ID 列表
     * @param orgId 组织 ID
     * @param excludeSagaIds 需要排除的 Saga 实例 ID 集合；空集合不排除任何实例
     * @return 活动实例列表
     */
    List<SagaInstance> selectActiveByBusinessRootsExcludeIds(@Param("businessType") Integer businessType,
                                                             @Param("rootBusinessIds") List<Long> rootBusinessIds,
                                                             @Param("orgId") Long orgId,
                                                             @Param("excludeSagaIds") List<Long> excludeSagaIds);

    /**
     * 跨租户查询应由恢复任务推进的 Saga 实例。
     *
     * @param now 当前时间
     * @param limit 批量上限
     * @return 到期实例
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SagaInstance> selectDueInstancesIgnoreTenant(@Param("now") LocalDateTime now,
                                                         @Param("limit") int limit);

    /**
     * 跨租户按主键查询 Saga 实例，供管理端排障接口在切换操作人上下文前加载。
     *
     * @param id 实例 ID
     * @return 实例；不存在返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    SagaInstance selectByIdIgnoreTenant(@Param("id") Long id);

    /**
     * 跨租户按主键批量查询 Saga 实例，供管理端排障接口批量加载与回读快照。
     *
     * @param ids 实例 ID 集合
     * @return 实例列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SagaInstance> selectByIdsIgnoreTenant(@Param("ids") List<Long> ids);

    /**
     * 管理端把待修复实例复位为正向执行中，配合人工确认后的强制重发。
     *
     * <p>排障接口专用，仅配合单实例 force 使用；关键事实修复（7）与终态一律不动，
     * 避免跳过关键节点语义。</p>
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param now 当前时间
     * @return 复位的实例数
     */
    @InterceptorIgnore(tenantLine = "true")
    int resetRepairToRunning(@Param("sagaInstanceId") Long sagaInstanceId, @Param("now") LocalDateTime now);

    /**
     * 统计需要修复的实例数量。
     *
     * @return 修复待处理数量
     */
    @InterceptorIgnore(tenantLine = "true")
    long countRepairRequiredIgnoreTenant();

    /**
     * 统计长时间无有效租约的执行中实例数量。
     *
     * @param now 当前时间
     * @param stuckBefore 滞留阈值
     * @return 滞留数量
     */
    @InterceptorIgnore(tenantLine = "true")
    long countStuckRunningIgnoreTenant(@Param("now") LocalDateTime now,
                                       @Param("stuckBefore") LocalDateTime stuckBefore);

    /**
     * CAS 领取一个 Saga 实例租约。
     *
     * @param id 实例 ID
     * @param version 读取到的版本
     * @param owner 执行器标识
     * @param leaseUntil 新租约截止时间
     * @param now 当前时间
     * @return 成功更新行数
     */
    int claimLease(@Param("id") Long id, @Param("version") Long version,
                   @Param("owner") String owner, @Param("leaseUntil") LocalDateTime leaseUntil,
                   @Param("now") LocalDateTime now);

    /**
     * 在步骤成功后更新实例当前位置和关键节点。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param stepId 已完成步骤 ID
     * @param criticalStepNo 本次关键步骤号；非关键传 null
     * @param now 当前时间
     * @return 成功更新行数
     */
    int advanceAfterStepSuccess(@Param("id") Long id, @Param("version") Long version,
                                @Param("stepId") Long stepId, @Param("criticalStepNo") Integer criticalStepNo,
                                @Param("now") LocalDateTime now);

    /**
     * 正向步骤全部成功后关闭 Saga。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markCompleted(@Param("id") Long id, @Param("version") Long version,
                      @Param("now") LocalDateTime now);

    /**
     * 补偿步骤全部成功后关闭 Saga，并记录为已回滚。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markRolledBack(@Param("id") Long id, @Param("version") Long version,
                       @Param("now") LocalDateTime now);

    /**
     * 将远程结果未知的实例置为待查询状态。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param nextRetryAt 下次查询时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markUnknown(@Param("id") Long id, @Param("version") Long version,
                    @Param("nextRetryAt") LocalDateTime nextRetryAt,
                    @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                    @Param("now") LocalDateTime now);

    /**
     * 在未跨关键节点时切换到自动补偿状态。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int enterCompensating(@Param("id") Long id, @Param("version") Long version,
                          @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                          @Param("now") LocalDateTime now);

    /**
     * 将不安全或稳定失败的 Saga 转入修复待处理。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markRepairRequired(@Param("id") Long id, @Param("version") Long version,
                           @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                           @Param("now") LocalDateTime now);

    /**
     * 记录关键库存事实已经成功、但 ERP 后续步骤待修复。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markCriticalRepairRequired(@Param("id") Long id, @Param("version") Long version,
                                   @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                                   @Param("now") LocalDateTime now);

    /**
     * 记录退避重试时间。
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param nextRetryAt 下次执行时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int scheduleRetry(@Param("id") Long id, @Param("version") Long version,
                      @Param("nextRetryAt") LocalDateTime nextRetryAt,
                      @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                      @Param("now") LocalDateTime now);

    /**
     * 业务失败收尾完成后以明确失败关闭 Saga，并释放活动业务门禁键。
     *
     * <p>只允许从非补偿方向的非终态迁移；补偿方向仍由 markRolledBack 收口，
     * 防止补偿未完成时误释放门禁键。</p>
     *
     * @param id 实例 ID
     * @param version 当前版本
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markFailedTerminal(@Param("id") Long id, @Param("version") Long version,
                           @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                           @Param("now") LocalDateTime now);
}
