package com.huake.erp.saga;

import cn.hutool.crypto.digest.DigestUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;

import javax.annotation.Resource;
import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saga 实例执行器。
 *
 * <p>一个实例按步骤串行推进。远程步骤只重放登记时固化的 operationId 和请求报文，本地步骤由
 * 独立事务同时提交业务事实与步骤成功状态。关键步骤成功后，实例只能重试或转修复，禁止自动补偿。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaExecutor {

    /** 单次直接执行的最大推进步骤数，避免异常定义的 Saga 长时间占用调度线程。 */
    private static final int MAX_STEPS_PER_RUN = 32;

    /** 当前进程标识，用于租约归属与排查。 */
    private static final String OWNER_TAG = ManagementFactory.getRuntimeMXBean().getName().replace('@', '-');

    /**
     * 进程内退避自唤醒调度线程。
     *
     * <p>退避重试到点后的再推进不能只依赖恢复任务：恢复任务未部署或未启动的环境里
     * （如本地联调），退避中的实例将无人驱动而卡死（TX-177 方案A遗留洞）。唤醒任务
     * 只负责触发推进，实际执行仍受实例与步骤双层租约 CAS 约束，与恢复任务并发安全；
     * 单线程足够，推进耗时只造成唤醒延迟，不影响正确性。</p>
     *
     * <p>线程创建时经继承式 ThreadLocal 固化创建者线程凭证的污染由唤醒任务自行清理
     * （见 {@link #scheduleSelfWake}），本线程池永不复用请求线程上下文。</p>
     */
    private static final ScheduledExecutorService SELF_WAKE_EXECUTOR = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "saga-self-wake");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 状态依赖型稳定拒绝错误码集合。
     *
     * <p>此类拒绝由前序库存事实尚未到位引起（如销售变更链中承诺调整与出运冲销两个 Saga 并发
     * 派发、动作 38 先到 WMS 时目标占用量小于当时已分配量被 51008 拒绝），前序事实完成后按原
     * operationId 重发即可成功；WMS 对同号 REJECTED 记录会 CAS 复活并重新执行领域动作。
     * 同步写响应为数字码 51008，结果查询为符号码，两种形式必须同时识别。</p>
     */
    private static final Set<String> STATE_DEPENDENT_REJECT_CODES = Set.of("WMS_RESERVATION_INSUFFICIENT", "51008");

    @Resource
    private SagaInstanceMapper instanceMapper;

    @Resource
    private SagaStepMapper stepMapper;

    @Resource
    private SagaParticipantRegistry participantRegistry;

    @Resource
    private SagaFailureHandlerRegistry failureHandlerRegistry;

    @Resource
    private SagaStateService stateService;

    @Resource
    private SagaHandlerRegistry handlerRegistry;

    @Resource
    private SagaLocalStepRunner localStepRunner;

    @Resource
    private SagaProperties properties;

    @Resource
    private SagaOperatorContextService operatorContextService;

    /**
     * 推进一个 Saga 实例。
     *
     * <p>每轮只领取并提交一个步骤；步骤成功后再次读取实例继续推进，确保每次 CAS 都基于最新
     * version。结果未知和本地异常只安排后续恢复，绝不在同一轮隐式重复远程写操作。</p>
     *
     * @param sagaId Saga 实例 ID
     */
    public void executeSaga(Long sagaId) {
        for (int executedCount = 0; executedCount < MAX_STEPS_PER_RUN; executedCount++) {
            SagaInstance saga = instanceMapper.selectById(sagaId);
            if (saga == null || SagaInstanceStatusEnum.isTerminal(saga.getSagaStatus())) {
                return;
            }
            SagaInstance claimedSaga = claimSaga(saga);
            if (claimedSaga == null) {
                return;
            }
            if (!executeNextStep(claimedSaga)) {
                return;
            }
        }
        log.warn("Saga 单轮推进达到步骤上限，等待下一轮调度，sagaId={}，limit={}",
                sagaId, MAX_STEPS_PER_RUN);
    }

    /**
     * CAS 领取一个实例，并取得包含新版本号的最新记录。
     *
     * @param saga 读取到的实例
     * @return 成功领取后的最新实例；并发冲突时返回 null
     */
    private SagaInstance claimSaga(SagaInstance saga) {
        LocalDateTime now = LocalDateTime.now();
        int rows = instanceMapper.claimLease(saga.getId(), saga.getVersion(), OWNER_TAG,
                now.plusSeconds(properties.getLeaseSeconds()), now);
        if (rows != 1) {
            log.debug("Saga 租约已被其他执行器领取，sagaId={}", saga.getId());
            return null;
        }
        return instanceMapper.selectById(saga.getId());
    }

    /**
     * 找出并执行当前实例下一步。
     *
     * @param saga 已领取的实例
     * @return 已成功推进一个步骤时返回 true；等待、终态或失败处理时返回 false
     */
    private boolean executeNextStep(SagaInstance saga) {
        List<SagaStep> steps = stepMapper.selectBySagaInstanceId(saga.getId());
        SagaStep nextStep = selectNextStep(saga, steps, LocalDateTime.now());
        if (nextStep == null && isCurrentStageCompleted(saga, steps)) {
            stateService.finishIfNoStep(saga);
            log.info("Saga 已完成，sagaId={}，status={}", saga.getId(), saga.getSagaStatus());
            return false;
        }
        if (nextStep == null) {
            return false;
        }
        boolean requiresIntervention = requiresQuery(nextStep);
        SagaStep claimedStep = claimStep(nextStep);
        if (claimedStep == null) {
            return false;
        }
        if (SagaStepTypeEnum.REMOTE.getValue().equals(claimedStep.getStepType())) {
            return executeRemoteStep(saga, claimedStep, steps, requiresIntervention);
        }
        if (SagaStepTypeEnum.LOCAL.getValue().equals(claimedStep.getStepType())) {
            return executeLocalStep(saga, claimedStep, steps);
        }
        enterOrRescheduleRepair(saga, claimedStep, "SAGA_STEP_TYPE_UNSUPPORTED",
                "Saga 步骤类型未接入执行器：" + claimedStep.getStepType());
        return false;
    }

    /**
     * 按 Saga 当前阶段选择一个可运行步骤。
     *
     * @param saga 当前实例
     * @param steps 全部步骤
     * @param now 当前时间
     * @return 可执行步骤；当前阶段暂不可执行时返回 null
     */
    private SagaStep selectNextStep(SagaInstance saga, List<SagaStep> steps, LocalDateTime now) {
        Map<Long, SagaStep> stepsById = steps.stream()
                .collect(Collectors.toMap(SagaStep::getId, Function.identity()));
        if (isCompensationStage(saga)) {
            return selectCompensationStep(steps, stepsById, now);
        }
        return selectForwardStep(steps, stepsById, now);
    }

    /**
     * 正向阶段按步骤号顺序选择第一个未完成步骤。
     */
    private SagaStep selectForwardStep(List<SagaStep> steps, Map<Long, SagaStep> stepsById,
                                          LocalDateTime now) {
        List<SagaStep> forwardSteps = steps.stream()
                .filter(step -> SagaStepPhaseEnum.FORWARD.getValue().equals(step.getStepPhase()))
                .sorted(Comparator.comparing(SagaStep::getStepNo).thenComparing(SagaStep::getId))
                .toList();
        for (SagaStep step : forwardSteps) {
            if (SagaStepStatusEnum.SUCCEEDED.getValue().equals(step.getStepStatus())) {
                continue;
            }
            if (!dependsOnSucceeded(step, stepsById) || !isDue(step, now)) {
                return null;
            }
            return step;
        }
        return null;
    }

    /**
     * 补偿阶段按反向顺序执行已成功正向步骤对应的显式补偿步骤。
     */
    private SagaStep selectCompensationStep(List<SagaStep> steps, Map<Long, SagaStep> stepsById,
                                               LocalDateTime now) {
        List<SagaStep> compensationSteps = steps.stream()
                .filter(step -> SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase()))
                .filter(step -> compensatedForwardStepSucceeded(step, stepsById))
                .sorted(Comparator.comparing(SagaStep::getStepNo).reversed()
                        .thenComparing(SagaStep::getId, Comparator.reverseOrder()))
                .toList();
        for (SagaStep step : compensationSteps) {
            if (SagaStepStatusEnum.COMPENSATED.getValue().equals(step.getStepStatus())) {
                continue;
            }
            if (!dependsOnSucceeded(step, stepsById) || !isDue(step, now)) {
                return null;
            }
            return step;
        }
        return null;
    }

    /**
     * 判断实例当前阶段的所有必要步骤是否已经成功。
     */
    private boolean isCurrentStageCompleted(SagaInstance saga, List<SagaStep> steps) {
        if (isCompensationStage(saga)) {
            Map<Long, SagaStep> stepsById = steps.stream()
                    .collect(Collectors.toMap(SagaStep::getId, Function.identity()));
            return steps.stream()
                    .filter(step -> SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase()))
                    .filter(step -> compensatedForwardStepSucceeded(step, stepsById))
                    .allMatch(step -> SagaStepStatusEnum.COMPENSATED.getValue().equals(step.getStepStatus()));
        }
        return steps.stream()
                .filter(step -> SagaStepPhaseEnum.FORWARD.getValue().equals(step.getStepPhase()))
                .allMatch(step -> SagaStepStatusEnum.SUCCEEDED.getValue().equals(step.getStepStatus()));
    }

    /**
     * 判断当前实例是否应继续沿补偿方向推进。
     *
     * <p>补偿步骤转入待修复后实例状态为 REPAIR_REQUIRED，但 rollbackRequested 仍保留补偿方向。
     * 修复代码上线后恢复任务必须继续补偿，不能误回正向步骤。</p>
     *
     * @param saga 当前实例
     * @return 是否处于补偿方向
     */
    private boolean isCompensationStage(SagaInstance saga) {
        return SagaInstanceStatusEnum.COMPENSATING.getValue().equals(saga.getSagaStatus())
                || (SagaInstanceStatusEnum.REPAIR_REQUIRED.getValue().equals(saga.getSagaStatus())
                && Integer.valueOf(1).equals(saga.getRollbackRequested()));
    }

    /**
     * 领取一个步骤，成功后重新查询以获得新的乐观锁版本。
     */
    private SagaStep claimStep(SagaStep step) {
        LocalDateTime now = LocalDateTime.now();
        int rows = stepMapper.claimLease(step.getId(), step.getVersion(), OWNER_TAG,
                now.plusSeconds(properties.getLeaseSeconds()), now);
        if (rows != 1) {
            log.debug("Saga 步骤租约已变化，stepId={}，sagaId={}", step.getId(), step.getSagaInstanceId());
            return null;
        }
        return stepMapper.selectById(step.getId());
    }

    /**
     * 执行一个已领取的 WMS 远程步骤。
     */
    private boolean executeRemoteStep(SagaInstance saga, SagaStep step, List<SagaStep> steps,
                                      boolean requiresIntervention) {
        if (!hasValidRemoteRequest(step)) {
            enterOrRescheduleRepair(saga, step, "SAGA_REQUEST_INVALID",
                    "Saga 远程步骤请求未固化或摘要不一致");
            return false;
        }
        String routeKey = requiresIntervention ? step.getQueryExecutorKey()
                : isCompensationStep(step) ? step.getCompensationExecutorKey() : step.getExecutorKey();
        if (routeKey == null || routeKey.isBlank()) {
            enterOrRescheduleRepair(saga, step, "SAGA_ROUTE_NOT_CONFIGURED",
                    "Saga 远程步骤缺少执行路由：" + step.getStepNo());
            return false;
        }
        SagaParticipantAdapter participant;
        try {
            participant = participantRegistry.get(step.getTargetService(), routeKey);
        } catch (RuntimeException exception) {
            enterOrRescheduleRepair(saga, step, "SAGA_PARTICIPANT_NOT_FOUND",
                    "Saga 参与服务未注册：" + step.getTargetService());
            return false;
        }
        RemoteStepResult result = requiresIntervention
                ? participant.query(step)
                : isCompensationStep(step) ? participant.compensate(step) : participant.execute(step);
        return switch (result.getOutcome()) {
            case SUCCESS -> markRemoteSucceeded(saga, step, result);
            // 写调用异常后结果未知：保持只查询闸门，下一轮仅按原 operationId 查询
            case PENDING -> requiresIntervention
                    ? scheduleResendRetry(saga, step, result)
                    : scheduleRetry(saga, step, result);
            case REJECTED -> handleStableFailure(saga, step, steps, result);
            case REQUIRES_INTERVENTION -> {
                enterOrRescheduleRepair(saga, step, truncate(result.getErrorCode()),
                        truncate(result.getErrorMessage()));
                yield false;
            }
        };
    }

    /**
     * 在独立事务中执行 ERP 本地步骤；异常按退避策略由恢复任务继续处理。
     */
    private boolean executeLocalStep(SagaInstance saga, SagaStep step, List<SagaStep> steps) {
        SagaStepHandler handler;
        try {
            handler = handlerRegistry.get(step.getHandlerKey());
        } catch (RuntimeException exception) {
            enterOrRescheduleRepair(saga, step, "SAGA_HANDLER_NOT_FOUND",
                    "Saga 本地步骤处理器未注册：" + step.getHandlerKey());
            return false;
        }
        try {
            localStepRunner.run(saga, step, handler);
            return true;
        } catch (RuntimeException exception) {
            return scheduleLocalRetry(saga, step, steps, exception);
        }
    }

    /**
     * 记录远程成功回执并继续下一步骤。
     */
    private boolean markRemoteSucceeded(SagaInstance saga, SagaStep step, RemoteStepResult result) {
        stateService.markRemoteSucceeded(saga, step, result.getResultPayloadJson());
        log.info("Saga 远程步骤成功，sagaId={}，stepNo={}，operationId={}",
                saga.getId(), step.getStepNo(), step.getOperationId());
        return true;
    }

    /**
     * 判断步骤是否为显式补偿步骤。
     *
     * @param step Saga 步骤
     * @return 是否为补偿步骤
     */
    private boolean isCompensationStep(SagaStep step) {
        return SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase());
    }

    /**
     * 对结果未知的远程写调用安排退避重试。
     *
     * <p>未知结果绝不允许升级为自动补偿或业务失败收尾：远程事实可能已生效，
     * 重试耗尽后只能转入修复闸门，由查询或人工确认后再继续。</p>
     *
     * @param saga 已领取实例
     * @param step 已领取远程步骤
     * @param result 未知结果载体
     * @return 始终返回 false，结束本轮推进
     */
    private boolean scheduleRetry(SagaInstance saga, SagaStep step, RemoteStepResult result) {
        int nextRetryCount = step.getRetryCount() + 1;
        if (isRepairState(saga)) {
            return scheduleRepairRetry(saga, step, result.getErrorCode(), result.getErrorMessage());
        }
        if (nextRetryCount > properties.getMaxRetries()) {
            enterOrRescheduleRepair(saga, step, truncate(result.getErrorCode()),
                    truncate(result.getErrorMessage()));
            log.error("Saga 远程步骤重试耗尽仍结果未知，转入修复闸门，禁止自动补偿，sagaId={}，stepNo={}，operationId={}",
                    saga.getId(), step.getStepNo(), step.getOperationId());
            return false;
        }
        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(properties.backoffSeconds(nextRetryCount));
        stateService.markUnknown(saga, step, nextRetryAt, truncate(result.getErrorCode()),
                truncate(result.getErrorMessage()));
        // 退避落库后同步注册进程内到点自唤醒，正常链路不依赖恢复任务调度（TX-177 方案A遗留洞）
        scheduleSelfWake(saga.getId(), nextRetryAt);
        log.warn("Saga 远程步骤结果未知，等待重试，sagaId={}，stepNo={}，operationId={}，nextRetryAt={}",
                saga.getId(), step.getStepNo(), step.getOperationId(), nextRetryAt);
        return false;
    }

    /**
     * 查询后仍结果未知的步骤允许按原 operationId 幂等重发。
     *
     * <p>查询路由只确认了无记录、已接收或处理中，均未产生需要回避的未知库存事实，
     * 参与服务按稳定 operationId 幂等去重，重发安全；步骤回到待重试状态后，
     * 下一轮改走执行路由，避免永远停留在只查询循环。</p>
     *
     * @param saga 已领取实例
     * @param step 已领取远程步骤
     * @param result 查询后的未知结果载体
     * @return 始终返回 false，结束本轮推进
     */
    private boolean scheduleResendRetry(SagaInstance saga, SagaStep step, RemoteStepResult result) {
        if (isRepairState(saga)) {
            return scheduleRepairRetry(saga, step, result.getErrorCode(), result.getErrorMessage());
        }
        int nextRetryCount = step.getRetryCount() + 1;
        if (nextRetryCount > properties.getMaxRetries()) {
            enterOrRescheduleRepair(saga, step, truncate(result.getErrorCode()),
                    truncate(result.getErrorMessage()));
            log.error("Saga 远程步骤查询与重发均耗尽仍结果未知，转入修复闸门，sagaId={}，stepNo={}，operationId={}",
                    saga.getId(), step.getStepNo(), step.getOperationId());
            return false;
        }
        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(properties.backoffSeconds(nextRetryCount));
        stateService.scheduleRetry(saga, step, nextRetryAt, truncate(result.getErrorCode()),
                truncate(result.getErrorMessage()));
        // 退避落库后同步注册进程内到点自唤醒，正常链路不依赖恢复任务调度（TX-177 方案A遗留洞）
        scheduleSelfWake(saga.getId(), nextRetryAt);
        log.warn("Saga 远程步骤查询仍未知，安排同 operationId 重发，sagaId={}，stepNo={}，operationId={}，nextRetryAt={}",
                saga.getId(), step.getStepNo(), step.getOperationId(), nextRetryAt);
        return false;
    }

    /**
     * 对本地步骤异常安排退避；超过上限后按该步骤失败策略处理。
     */
    private boolean scheduleLocalRetry(SagaInstance saga, SagaStep step, List<SagaStep> steps,
                                       RuntimeException exception) {
        int nextRetryCount = step.getRetryCount() + 1;
        if (isRepairState(saga)) {
            return scheduleRepairRetry(saga, step, exception.getClass().getSimpleName(), exception.getMessage());
        }
        if (nextRetryCount > properties.getMaxRetries()) {
            RemoteStepResult result = RemoteStepResult.rejected(
                    exception.getClass().getSimpleName(), exception.getMessage());
            return handleStableFailure(saga, step, steps, result);
        }
        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(properties.backoffSeconds(nextRetryCount));
        stateService.scheduleRetry(saga, step, nextRetryAt, exception.getClass().getSimpleName(),
                truncate(exception.getMessage()));
        // 退避落库后同步注册进程内到点自唤醒，正常链路不依赖恢复任务调度（TX-177 方案A遗留洞）：
        // 供货计划承诺调整的前置冲销等待步骤抛异常退避后，若恢复任务未启动将无人再推进实例
        scheduleSelfWake(saga.getId(), nextRetryAt);
        log.warn("Saga 本地步骤失败，等待重试，sagaId={}，stepNo={}，handler={}，nextRetryAt={}",
                saga.getId(), step.getStepNo(), step.getHandlerKey(), nextRetryAt, exception);
        return false;
    }

    /**
     * 按退避到期时间安排进程内自唤醒，到点直接推进实例。
     *
     * <p>唤醒后推进仍走 {@link #executeSaga(Long)} 的租约与版本 CAS，与恢复任务、
     * 其他节点并发唤醒天然互斥；实例已终态或租约被持有时直接返回，重复注册的
     * 唤醒无副作用。进程重启丢失调度任务时不影响正确性，由恢复任务兜底捞起。</p>
     *
     * <p>线程池线程在创建时会经继承式 ThreadLocal 固化创建者线程的用户凭证（含
     * accessToken），操作人重新登录后旧凭证失效，携带它重发远程步骤会被 WMS 安全校验
     * 401 拒绝、退避重试永不收敛（TX-179）。因此每次唤醒先清理继承的安全与请求上下文，
     * 再按单据登记人解析操作人上下文（在线凭证优先、离线降级内部服务凭证），
     * 与恢复任务同一套凭证口径；执行完毕后再次清理，杜绝凭证跨任务残留。</p>
     *
     * @param sagaId Saga 实例 ID
     * @param nextRetryAt 退避到期时间
     */
    private void scheduleSelfWake(Long sagaId, LocalDateTime nextRetryAt) {
        long delayMs = Math.max(0, Duration.between(LocalDateTime.now(), nextRetryAt).toMillis());
        SELF_WAKE_EXECUTOR.schedule(() -> {
            // 摘除线程创建时继承的过期凭证与遗留请求上下文，防止固化的 accessToken 随重试外发
            HuakeSecurityContextHolder.clearContext();
            RequestContextHolder.resetRequestAttributes();
            try {
                SagaInstance saga = instanceMapper.selectByIdIgnoreTenant(sagaId);
                if (saga != null) {
                    HuakeSecurityContextHolder.setContext(operatorContextService.resolveOperatorUser(saga));
                }
                executeSaga(sagaId);
            } catch (RuntimeException exception) {
                log.warn("Saga 退避自唤醒推进异常，等待恢复任务兜底，sagaId={}", sagaId, exception);
            } finally {
                HuakeSecurityContextHolder.clearContext();
                RequestContextHolder.resetRequestAttributes();
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 处理稳定失败：仅在未跨关键节点且补偿定义完整时进入自动补偿；
     * 有业务失败收尾处理器的正向步骤在收尾成功后以明确失败终态关闭，其余转修复。
     */
    private boolean handleStableFailure(SagaInstance saga, SagaStep step, List<SagaStep> steps,
                                        RemoteStepResult result) {
        String errorCode = truncate(result.getErrorCode());
        String errorMessage = truncate(result.getErrorMessage());
        if (isRepairState(saga)) {
            // 修复中再次确认稳定失败：收尾处理器可重入，成功后关闭实例并释放门禁键
            if (tryFinishFailure(saga, step, errorCode, errorMessage)) {
                return false;
            }
            return scheduleRepairRetry(saga, step, errorCode, errorMessage);
        }
        if (SagaInstanceStatusEnum.COMPENSATING.getValue().equals(saga.getSagaStatus())
                || SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase())) {
            enterOrRescheduleRepair(saga, step, errorCode, errorMessage);
            log.error("Saga 补偿步骤稳定失败，等待修复后继续补偿，sagaId={}，stepNo={}",
                    saga.getId(), step.getStepNo());
            return false;
        }
        if (canAutoCompensate(saga, step, steps)) {
            stateService.enterCompensating(saga, step, errorCode, errorMessage);
            log.warn("Saga 稳定失败，进入显式补偿，sagaId={}，stepNo={}", saga.getId(), step.getStepNo());
            return false;
        }
        // 状态依赖型拒绝先按原 operationId 有界重发（TX-177）：待修复态每轮只走查询路由，
        // WMS 侧已存的 REJECTED 结果被无限复用，永不重发写调用，瞬态竞态被固化为永久卡死；
        // 重发受 maxRetries 约束，耗尽仍落修复闸门，终态与现状一致。
        if (!isCompensationStep(step)
                && SagaCompensationPolicyEnum.RETRY_ONLY.getValue().equals(step.getFailurePolicy())
                && STATE_DEPENDENT_REJECT_CODES.contains(errorCode)) {
            return scheduleResendRetry(saga, step, result);
        }
        if (tryFinishFailure(saga, step, errorCode, errorMessage)) {
            return false;
        }
        enterOrRescheduleRepair(saga, step, errorCode, errorMessage);
        log.error("Saga 稳定失败，进入代码修复或人工处理，sagaId={}，stepNo={}，criticalStepNo={}",
                saga.getId(), step.getStepNo(), saga.getCriticalStepNo());
        return false;
    }

    /**
     * 执行业务失败收尾并在成功后以明确失败终态关闭 Saga。
     *
     * <p>仅正向步骤且非补偿方向可收尾：补偿方向的失败只能修复后继续补偿。
     * 处理器必须幂等（基于单据旧状态 CAS），抛出异常时保持修复闸门，
     * 待下一次稳定失败确认时重试；未配置处理器时不自动收尾，避免业务停留在中间态却被释放门禁键。</p>
     *
     * <p>关键事实守卫：实例已记录 criticalStepNo 时（如多步链路中前置出库/入库动作已成功），
     * 失败收尾终态关闭会释放门禁键并停止恢复重试，导致已发生的库存事实失去追踪；
     * 此时禁止收尾，转入关键事实修复态由恢复任务继续兜底。</p>
     *
     * @param saga 当前实例
     * @param step 明确失败的正向步骤
     * @param errorCode 稳定错误码
     * @param errorMessage 错误信息
     * @return 收尾成功并已终态关闭时返回 true
     */
    private boolean tryFinishFailure(SagaInstance saga, SagaStep step, String errorCode, String errorMessage) {
        if (!SagaStepPhaseEnum.FORWARD.getValue().equals(step.getStepPhase()) || isCompensationStage(saga)) {
            return false;
        }
        SagaFailureHandler handler = failureHandlerRegistry.find(step.getFailureHandlerKey());
        if (handler == null) {
            return false;
        }
        if (saga.getCriticalStepNo() != null) {
            log.error("Saga 前置关键库存事实已成功（criticalStepNo={}），禁止业务收尾终态关闭释放门禁键，"
                            + "转入关键事实修复态继续追踪，sagaId={}，failedStepNo={}，handler={}",
                    saga.getCriticalStepNo(), saga.getId(), step.getStepNo(), step.getFailureHandlerKey());
            return false;
        }
        try {
            handler.handle(saga, step, errorCode, errorMessage);
        } catch (RuntimeException exception) {
            log.error("Saga 失败收尾处理器执行异常，保持修复闸门等待下次稳定失败确认，sagaId={}，stepId={}，handlerKey={}",
                    saga.getId(), step.getId(), step.getFailureHandlerKey(), exception);
            return false;
        }
        stateService.finishFailed(saga, step, errorCode, errorMessage);
        log.warn("Saga 稳定失败并完成业务收尾，实例已终态关闭，sagaId={}，stepNo={}，handler={}",
                saga.getId(), step.getStepNo(), step.getFailureHandlerKey());
        return true;
    }

    /**
     * 待修复实例仍由原恢复任务兜底，但使用最长退避避免持续冲击同一稳定故障。
     *
     * @param saga 待修复实例
     * @param step 当前失败步骤
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     * @return 固定返回 false，结束本轮推进
     */
    private boolean scheduleRepairRetry(SagaInstance saga, SagaStep step, String errorCode,
                                        String errorMessage) {
        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(properties.getMaxBackoffSeconds());
        stateService.scheduleInterventionCheck(saga, step, nextRetryAt, truncate(errorCode),
                truncate(errorMessage));
        log.warn("Saga 待修复步骤仍失败，保持人工闸门并按最长退避等待，sagaId={}，stepNo={}，nextRetryAt={}",
                saga.getId(), step.getStepNo(), nextRetryAt);
        return false;
    }

    /**
     * 首次稳定失败进入待修复；待修复实例再次失败时按最长退避重新排队。
     *
     * @param saga 当前实例
     * @param step 当前步骤
     * @param errorCode 错误码
     * @param errorMessage 错误信息
     */
    private void enterOrRescheduleRepair(SagaInstance saga, SagaStep step, String errorCode,
                                         String errorMessage) {
        if (isRepairState(saga)) {
            scheduleRepairRetry(saga, step, errorCode, errorMessage);
            return;
        }
        if (saga.getCriticalStepNo() != null) {
            stateService.markCriticalRepairRequired(saga, step, truncate(errorCode), truncate(errorMessage));
            return;
        }
        stateService.markRepairRequired(saga, step, truncate(errorCode), truncate(errorMessage));
    }

    /**
     * 判断当前失败是否可以安全发起自动补偿。
     */
    private boolean canAutoCompensate(SagaInstance saga, SagaStep failedStep, List<SagaStep> steps) {
        if (!SagaCompensationPolicyEnum.AUTO_COMPENSATE.getValue().equals(failedStep.getFailurePolicy())
                || saga.getCriticalStepNo() != null || steps.isEmpty()
                || steps.stream().anyMatch(step -> SagaStepPhaseEnum.FORWARD.getValue().equals(step.getStepPhase())
                && SagaStepStatusEnum.SUCCEEDED.getValue().equals(step.getStepStatus())
                && SagaFactLevelEnum.isIrreversible(step.getFactLevel()))) {
            return false;
        }
        List<SagaStep> succeededForwardSteps = steps.stream()
                .filter(step -> SagaStepPhaseEnum.FORWARD.getValue().equals(step.getStepPhase()))
                .filter(step -> SagaStepStatusEnum.SUCCEEDED.getValue().equals(step.getStepStatus()))
                .toList();
        if (succeededForwardSteps.isEmpty()) {
            return false;
        }
        return succeededForwardSteps.stream().allMatch(forward -> steps.stream().anyMatch(compensation ->
                SagaStepPhaseEnum.COMPENSATION.getValue().equals(compensation.getStepPhase())
                        && Objects.equals(compensation.getCompensatesStepId(), forward.getId())));
    }

    /**
     * 结果未知或已进入人工修复的步骤只能走查询路由。
     */
    private boolean requiresQuery(SagaStep step) {
        return SagaStepStatusEnum.REQUIRES_INTERVENTION.getValue().equals(step.getStepStatus())
                || SagaStepStatusEnum.WAITING_RESULT.getValue().equals(step.getStepStatus())
                || SagaStepStatusEnum.CRITICAL_REPAIR_REQUIRED.getValue().equals(step.getStepStatus());
    }

    /**
     * 判断实例是否已经进入修复闸门。
     */
    private boolean isRepairState(SagaInstance saga) {
        return SagaInstanceStatusEnum.REPAIR_REQUIRED.getValue().equals(saga.getSagaStatus())
                || SagaInstanceStatusEnum.CRITICAL_REPAIR_REQUIRED.getValue().equals(saga.getSagaStatus());
    }

    /**
     * 校验远程步骤只使用已冻结且未损坏的请求报文。
     */
    private boolean hasValidRemoteRequest(SagaStep step) {
        return step.getOperationId() != null && step.getActionType() != null && step.getRequestPayload() != null
                && step.getRequestDigest() != null && DigestUtil.sha256Hex(step.getRequestPayload())
                .equals(step.getRequestDigest());
    }

    /**
     * 判断当前时间是否已允许领取该步骤。
     */
    private boolean isDue(SagaStep step, LocalDateTime now) {
        return (step.getNextRetryAt() == null || !step.getNextRetryAt().isAfter(now))
                && (step.getLeaseUntil() == null || step.getLeaseUntil().isBefore(now));
    }

    /**
     * 判断正向依赖是否已成功。
     */
    private boolean dependsOnSucceeded(SagaStep step, Map<Long, SagaStep> stepsById) {
        if (step.getDependsOnStepId() == null) {
            return true;
        }
        SagaStep dependency = stepsById.get(step.getDependsOnStepId());
        return dependency != null && SagaStepStatusEnum.SUCCEEDED.getValue().equals(dependency.getStepStatus());
    }

    /**
     * 判断补偿步骤对应的正向步骤是否确实已成功。
     */
    private boolean compensatedForwardStepSucceeded(SagaStep step, Map<Long, SagaStep> stepsById) {
        SagaStep forward = stepsById.get(step.getCompensatesStepId());
        return forward != null && SagaStepStatusEnum.SUCCEEDED.getValue().equals(forward.getStepStatus());
    }

    /**
     * 限制落库错误文本长度。
     */
    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }

}
