package com.huake.erp.saga;

import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * Saga 实例与步骤的一致状态推进服务。
 *
 * <p>远程调用不参与本地事务；但远程结果落库后的步骤状态、实例位置和失败策略决定必须在
 * 一个短事务里 CAS 提交，避免恢复任务观察到不一致的中间态。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaStateService {

    @Resource
    private SagaInstanceMapper instanceMapper;

    @Resource
    private SagaStepMapper stepMapper;

    /**
     * 原子记录一个远程步骤成功以及实例关键节点。
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param resultPayload WMS 回执 JSON
     */
    @Transactional(rollbackFor = Exception.class)
    public void markRemoteSucceeded(SagaInstance saga, SagaStep step, String resultPayload) {
        LocalDateTime now = LocalDateTime.now();
        int targetStatus = SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase())
                ? SagaStepStatusEnum.COMPENSATED.getValue() : SagaStepStatusEnum.SUCCEEDED.getValue();
        int stepRows = stepMapper.markSucceeded(step.getId(), step.getVersion(), targetStatus, resultPayload, now);
        int sagaRows = instanceMapper.advanceAfterStepSuccess(saga.getId(), saga.getVersion(), step.getId(),
                isCriticalFact(step) ? step.getStepNo() : null, now);
        requireBoth(saga, step, stepRows, sagaRows, "REMOTE_SUCCEEDED");
    }

    /**
     * 原子安排当前步骤及实例在退避后重试。
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param nextRetryAt 下次重试时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void scheduleRetry(SagaInstance saga, SagaStep step, LocalDateTime nextRetryAt,
                              String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.scheduleRetry(step.getId(), step.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        int sagaRows = instanceMapper.scheduleRetry(saga.getId(), saga.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "RETRY_WAIT");
    }

    /**
     * 原子记录远程结果未知；下一次执行只能查询原 operationId，不能再次写入。
     *
     * @param saga 已领取实例
     * @param step 已领取远程步骤
     * @param nextRetryAt 下次查询时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void markUnknown(SagaInstance saga, SagaStep step, LocalDateTime nextRetryAt,
                            String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.markUnknown(step.getId(), step.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        int sagaRows = instanceMapper.markUnknown(saga.getId(), saga.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "UNKNOWN");
    }

    /**
     * 原子保持人工修复状态并安排下一次只读检查。
     *
     * <p>步骤领取时会暂时进入执行中，本方法必须把步骤恢复为人工修复状态 7，同时保持实例
     * 为修复中。不能复用普通重试状态 3，否则下一轮会丢失远程写入闸门。</p>
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param nextRetryAt 下次检查时间
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void scheduleInterventionCheck(SagaInstance saga, SagaStep step, LocalDateTime nextRetryAt,
                                          String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = SagaInstanceStatusEnum.CRITICAL_REPAIR_REQUIRED.getValue().equals(saga.getSagaStatus())
                ? stepMapper.scheduleCriticalInterventionCheck(step.getId(), step.getVersion(), nextRetryAt,
                errorCode, errorMessage, now)
                : stepMapper.scheduleInterventionCheck(step.getId(), step.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        int sagaRows = instanceMapper.scheduleRetry(saga.getId(), saga.getVersion(), nextRetryAt,
                errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "REQUIRES_INTERVENTION");
    }

    /**
     * 原子把稳定失败的步骤与 Saga 转为修复待处理。
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void markRepairRequired(SagaInstance saga, SagaStep step, String errorCode,
                                   String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.markFailed(step.getId(), step.getVersion(),
                SagaStepStatusEnum.REQUIRES_INTERVENTION.getValue(), errorCode, errorMessage, now);
        int sagaRows = instanceMapper.markRepairRequired(saga.getId(), saga.getVersion(), errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "REPAIR_REQUIRED");
    }

    /**
     * 关键库存事实已经成功时，将当前失败步骤置为关键修复状态。
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void markCriticalRepairRequired(SagaInstance saga, SagaStep step, String errorCode,
                                           String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.markFailed(step.getId(), step.getVersion(),
                SagaStepStatusEnum.CRITICAL_REPAIR_REQUIRED.getValue(), errorCode, errorMessage, now);
        int sagaRows = instanceMapper.markCriticalRepairRequired(saga.getId(), saga.getVersion(),
                errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "CRITICAL_REPAIR_REQUIRED");
    }

    /**
     * 原子把失败步骤置为失败并在安全前提下进入补偿阶段。
     *
     * @param saga 已领取实例
     * @param step 已领取步骤
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void enterCompensating(SagaInstance saga, SagaStep step, String errorCode,
                                  String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.markFailed(step.getId(), step.getVersion(),
                SagaStepStatusEnum.FAILED.getValue(), errorCode, errorMessage, now);
        int sagaRows = instanceMapper.enterCompensating(saga.getId(), saga.getVersion(), errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "COMPENSATING");
    }

    /**
     * 完成无下一步骤的正向或补偿 Saga。
     *
     * @param saga 当前实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void finishIfNoStep(SagaInstance saga) {
        LocalDateTime now = LocalDateTime.now();
        int rows = Integer.valueOf(SagaInstanceStatusEnum.COMPENSATING.getValue()).equals(saga.getSagaStatus())
                ? instanceMapper.markRolledBack(saga.getId(), saga.getVersion(), now)
                : instanceMapper.markCompleted(saga.getId(), saga.getVersion(), now);
        if (rows != 1) {
            throw new IllegalStateException("Saga 终态状态已变化，sagaId=" + saga.getId());
        }
    }

    /**
     * 业务失败收尾处理器成功后，以明确失败终态关闭步骤与实例。
     *
     * <p>步骤置为失败已收尾 11，实例置为明确失败 8 并释放活动业务门禁键，
     * 允许业务单据在收尾后的状态上重新发起流程。</p>
     *
     * @param saga 已领取实例
     * @param step 明确失败且已完成业务收尾的步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void finishFailed(SagaInstance saga, SagaStep step, String errorCode,
                             String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        int stepRows = stepMapper.markFailed(step.getId(), step.getVersion(),
                SagaStepStatusEnum.FAILED_FINAL.getValue(), errorCode, errorMessage, now);
        int sagaRows = instanceMapper.markFailedTerminal(saga.getId(), saga.getVersion(),
                errorCode, errorMessage, now);
        requireBoth(saga, step, stepRows, sagaRows, "FAILED_FINAL");
    }

    /**
     * 校验实例和步骤同时成功推进。
     *
     * @param saga Saga 实例
     * @param step Saga 步骤
     * @param stepRows 步骤更新数量
     * @param sagaRows 实例更新数量
     * @param target 目标状态
     */
    private void requireBoth(SagaInstance saga, SagaStep step, int stepRows, int sagaRows,
                             String target) {
        if (stepRows == 1 && sagaRows == 1) {
            return;
        }
        log.warn("Saga 状态推进冲突，sagaId={}，stepId={}，target={}，stepRows={}，sagaRows={}",
                saga.getId(), step.getId(), target, stepRows, sagaRows);
        throw new IllegalStateException("Saga 状态已被并发修改");
    }

    /**
     * 关键性同时由事实等级和旧展示字段判断。
     */
    private boolean isCriticalFact(SagaStep step) {
        return Integer.valueOf(1).equals(step.getCriticalFlag())
                || SagaFactLevelEnum.isIrreversible(step.getFactLevel());
    }
}
