package com.huake.erp.saga.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.saga.entity.SagaStep;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Saga 步骤数据访问。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Mapper
public interface SagaStepMapper extends BaseMapper<SagaStep> {

    /**
     * 旧直发已出库成功、但完成步骤未保存数量明细时，批量补记数量，不修改原请求和步骤成功状态。
     *
     * @param records 原步骤 ID、版本及数量结果
     * @param orgId 当前销售组织
     * @return 补记行数，调用方须严格核对并与数量写入共用事务
     */
    int backfillInvoiceOutboundQuantities(@Param("records") List<SagaStep> records, @Param("orgId") Long orgId);

    /**
     * 当前读锁定重建实例的全部步骤，避免租约与步骤状态旧快照。
     *
     * @param sagaInstanceId 原实例
     * @param orgId 当前组织
     * @return 全部原步骤
     */
    List<SagaStep> selectForRebuild(@Param("sagaInstanceId") Long sagaInstanceId, @Param("orgId") Long orgId);


    /**
     * 按流程顺序加载一个 Saga 的全部步骤。
     *
     * @param sagaInstanceId Saga 实例 ID
     * @return 步骤列表
     */
    List<SagaStep> selectBySagaInstanceId(@Param("sagaInstanceId") Long sagaInstanceId);

    /**
     * 按操作号查询步骤行，供登记前检测终态失败 Saga 占用的操作号。
     *
     * @param operationIds 操作号集合
     * @return 占用这些操作号的步骤行
     */
    List<SagaStep> selectByOperationIds(@Param("operationIds") List<String> operationIds);

    /**
     * 归档终态失败 Saga 的步骤操作号，释放操作号唯一键供同号重新登记。
     *
     * <p>操作号追加旧实例 ID 保留审计痕迹，不改写远程请求报文。</p>
     *
     * @param ids 步骤 ID 集合
     * @return 归档行数
     */
    int archiveOperationIds(@Param("ids") List<Long> ids);

    /**
     * 查询指定 Saga 步骤。
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param stepNo 步骤序号
     * @param stepPhase 步骤阶段
     * @return 步骤；不存在返回 null
     */
    SagaStep selectByStepNo(@Param("sagaInstanceId") Long sagaInstanceId,
                               @Param("stepNo") Integer stepNo, @Param("stepPhase") Integer stepPhase);

    /**
     * CAS 领取一个步骤。
     *
     * @param id 步骤 ID
     * @param version 当前版本
     * @param owner 执行器标识
     * @param leaseUntil 新租约截止时间
     * @param now 当前时间
     * @return 成功更新行数
     */
    int claimLease(@Param("id") Long id, @Param("version") Long version,
                   @Param("owner") String owner, @Param("leaseUntil") LocalDateTime leaseUntil,
                   @Param("now") LocalDateTime now);

    /**
     * 标记步骤成功；补偿步骤写入补偿完成状态。
     *
     * @param id 步骤 ID
     * @param version 当前版本
     * @param targetStatus 成功目标状态
     * @param resultPayload 结果 JSON
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markSucceeded(@Param("id") Long id, @Param("version") Long version,
                      @Param("targetStatus") Integer targetStatus, @Param("resultPayload") String resultPayload,
                      @Param("now") LocalDateTime now);

    /**
     * 记录步骤退避重试。
     *
     * @param id 步骤 ID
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
     * 将远程步骤置为结果未知，后续只能通过查询原 operationId 确认。
     *
     * @param id 步骤 ID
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
     * 保持人工修复状态并安排下次只读检查。
     *
     * @param id 步骤 ID
     * @param version 当前版本
     * @param nextRetryAt 下次检查时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int scheduleInterventionCheck(@Param("id") Long id, @Param("version") Long version,
                                  @Param("nextRetryAt") LocalDateTime nextRetryAt,
                                  @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                                  @Param("now") LocalDateTime now);

    /**
     * 保持关键事实后的本地修复步骤状态，并安排下次检查。
     *
     * @param id 步骤 ID
     * @param version 当前版本
     * @param nextRetryAt 下次检查时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int scheduleCriticalInterventionCheck(@Param("id") Long id, @Param("version") Long version,
                                          @Param("nextRetryAt") LocalDateTime nextRetryAt,
                                          @Param("errorCode") String errorCode,
                                          @Param("errorMessage") String errorMessage,
                                          @Param("now") LocalDateTime now);

    /**
     * 标记步骤稳定失败或需要修复。
     *
     * @param id 步骤 ID
     * @param version 当前版本
     * @param targetStatus 失败目标状态
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @param now 当前时间
     * @return 成功更新行数
     */
    int markFailed(@Param("id") Long id, @Param("version") Long version,
                   @Param("targetStatus") Integer targetStatus,
                   @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                   @Param("now") LocalDateTime now);

    /**
     * 由本地成本步骤固化下一远程步骤的请求报文。
     *
     * @param step 已固化完整远程请求的目标步骤
     * @return 成功更新行数
     */
    int bindRemoteRequest(@Param("step") SagaStep step);

    /**
     * 管理端把一个 Saga 内退避等待中的步骤重置为立即到期。
     *
     * <p>排障接口专用：只重置下次重试时间，不改变重试次数、错误信息与步骤状态，
     * 领取时的版本 CAS 与租约校验原样生效。</p>
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param now 当前时间
     * @return 重置的步骤数
     */
    @InterceptorIgnore(tenantLine = "true")
    int forceDueNowByInstanceId(@Param("sagaInstanceId") Long sagaInstanceId, @Param("now") LocalDateTime now);

    /**
     * 管理端放行指定实例的人工修复与结果未知步骤，重回待重试以按原报文重发。
     *
     * <p>排障接口专用，仅配合单实例 force 使用：远程步骤按稳定 operationId 幂等，
     * 人工确认 WMS 无该操作记录后放行重发是安全的；关键事实修复与终态步骤不动。</p>
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param now 当前时间
     * @return 放行的步骤数
     */
    @InterceptorIgnore(tenantLine = "true")
    int forceReleaseByInstanceId(@Param("sagaInstanceId") Long sagaInstanceId, @Param("now") LocalDateTime now);

    /**
     * 管理端把全部仍在自动重试的退避等待步骤重置为立即到期。
     *
     * <p>只作用于实例仍处于执行中、补偿中或结果未知状态的步骤；实例已进入待修复、
     * 结果冲突、关键事实修复或终态的一律不动，由恢复任务按原节奏兜底。</p>
     *
     * @param now 当前时间
     * @return 重置的步骤数
     */
    @InterceptorIgnore(tenantLine = "true")
    int forceDueNowAll(@Param("now") LocalDateTime now);

    /**
     * 跨租户查询仍在自动重试且存在退避等待步骤的 Saga 实例 ID。
     *
     * @param limit 数量上限
     * @return Saga 实例 ID 列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectRetryWaitingSagaIdsIgnoreTenant(@Param("limit") int limit);

    /**
     * 跨租户批量查询多个 Saga 的全部步骤，供管理端排障接口一次性回读快照。
     *
     * @param sagaInstanceIdList Saga 实例 ID 集合
     * @return 步骤列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SagaStep> selectBySagaInstanceIdsIgnoreTenant(@Param("sagaInstanceIdList") List<Long> sagaInstanceIdList);

    /**
     * 批量读取SKU成功事件的原始冻结证明，避免JSON列规范化丢失数字小数位。
     *
     * @param orgId 当前组织
     * @param skuIds 原SKU集合
     * @return 已成功远程步骤
     */
    List<SagaStep> selectSucceededSkuProofs(@Param("orgId") Long orgId, @Param("skuIds") List<Long> skuIds);
}
