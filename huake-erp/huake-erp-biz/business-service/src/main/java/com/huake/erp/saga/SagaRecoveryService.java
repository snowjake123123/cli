package com.huake.erp.saga;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saga 恢复服务。
 *
 * <p>恢复任务只推进已经登记到 {@code wms_saga_instance} 的到期实例，不扫描业务单据或
 * WMS 历史请求。每个实例仍通过实例与步骤双层租约 CAS 保证多节点单飞。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaRecoveryService {

    private final AtomicLong repairRequiredCount = new AtomicLong();

    private final AtomicLong stuckRunningCount = new AtomicLong();

    @Resource
    private SagaInstanceMapper instanceMapper;

    @Resource
    private SagaStepMapper stepMapper;

    @Resource
    private SagaExecutor sagaExecutor;

    @Resource
    private SagaOperatorContextService operatorContextService;

    @Resource
    private SagaProperties properties;

    @Resource
    private MeterRegistry meterRegistry;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;

    /**
     * 注册 Saga 修复待处理与滞留实例监控指标。
     */
    @PostConstruct
    public void registerMetrics() {
        Gauge.builder("wms_saga_repair_required_count", repairRequiredCount, AtomicLong::doubleValue)
                .description("Saga修复待处理数量")
                .register(meterRegistry);
        Gauge.builder("wms_saga_stuck_running_count", stuckRunningCount, AtomicLong::doubleValue)
                .description("Saga长时间无有效租约数量")
                .register(meterRegistry);
    }

    /**
     * 恢复本轮到期 Saga。
     *
     * @return 本轮已尝试推进的 Saga 数量
     */
    public int recoverDueSagas() {
        LocalDateTime now = LocalDateTime.now();
        List<SagaInstance> sagas = instanceMapper.selectDueInstancesIgnoreTenant(now, properties.getBatchSize());
        log.info("Saga 恢复任务开始，dueCount={}", sagas.size());
        int processedCount = 0;
        for (SagaInstance saga : sagas) {
            // GGXM-2285：跳过本位币切换冻结组织的实例——恢复推进会直写 FINISH/COMPLETION
            // 步骤关联的业务表（含本位币重算表），与切换重算并发交叉；
            // 实例到期判定不变，冻结解除后下轮恢复自然推进
            if (baseCurrencyFreezeService.isFrozen(saga.getOrgId())) {
                log.warn("组织本位币切换执行中，Saga 恢复延后，sagaId={}，orgId={}", saga.getId(), saga.getOrgId());
                continue;
            }
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            try {
                HuakeSecurityContextHolder.setContext(operatorContextService.resolveOperatorUser(saga));
                sagaExecutor.executeSaga(saga.getId());
                processedCount++;
            } catch (RuntimeException exception) {
                log.error("Saga 恢复失败，sagaId={}", saga.getId(), exception);
            } finally {
                restoreSecurityContext(previous);
            }
        }
        refreshMonitoring(LocalDateTime.now());
        return processedCount;
    }

    /**
     * 管理端强制立即重试 Saga，同步推进，不依赖恢复任务调度。
     *
     * <p>排障接口专用：指定 sagaId 时只推进该实例（终态实例直接返回快照不再执行）；
     * 未指定时处理全部仍在自动重试的退避等待实例，待修复、结果冲突、关键事实修复
     * 与终态实例一律不动。force=true 会把退避等待步骤的下次重试时间重置为当前时间，
     * 指定单实例时还会放行人工修复（7）/结果未知（8）步骤重回待重试并按原报文重发、
     * 把待修复实例复位为执行中；全量模式不改变任何步骤状态。领取时的租约与版本
     * CAS 原样生效，每个实例独立隔离异常，单个失败不影响其余实例推进。</p>
     *
     * @param sagaId Saga 实例 ID；为空时处理全部退避等待实例
     * @param force true 时跳过退避等待立即重试
     * @return 重置与推进结果快照
     */
    public SagaAdminRetryResult retryNow(Long sagaId, boolean force) {
        log.info("Saga 管理端强制重试开始，sagaId={}，force={}", sagaId, force);
        SagaAdminRetryResult result = new SagaAdminRetryResult();
        // 1. 确定处理范围：单实例直接校验存在性，全量模式取仍在自动重试的退避等待实例
        List<Long> sagaIds;
        if (sagaId != null) {
            SagaInstance saga = instanceMapper.selectByIdIgnoreTenant(sagaId);
            if (saga == null) {
                throw new ServiceException(ResultCode.PARAM_MISS);
            }
            sagaIds = List.of(sagaId);
            // 单实例 force 额外放行人工修复/结果未知步骤，并把待修复实例复位为执行中：
            // 远程步骤按稳定 operationId 幂等，人工确认 WMS 侧无该操作记录后重发安全。
            LocalDateTime now = LocalDateTime.now();
            result.setResetStepCount(force
                    ? stepMapper.forceDueNowByInstanceId(sagaId, now)
                            + stepMapper.forceReleaseByInstanceId(sagaId, now)
                    : 0);
            if (force) {
                instanceMapper.resetRepairToRunning(sagaId, now);
            }
        } else {
            sagaIds = stepMapper.selectRetryWaitingSagaIdsIgnoreTenant(properties.getBatchSize());
            result.setResetStepCount(sagaIds.isEmpty() || !force ? 0 : stepMapper.forceDueNowAll(LocalDateTime.now()));
        }
        if (sagaIds.isEmpty()) {
            log.info("Saga 管理端强制重试完成，无待处理实例");
            return result;
        }
        // 2. 批量加载实例后逐个在原操作人上下文中同步推进，异常按实例隔离
        List<SagaInstance> sagas = instanceMapper.selectByIdsIgnoreTenant(sagaIds);
        Map<Long, String> errorBySagaId = new HashMap<>();
        for (SagaInstance saga : sagas) {
            errorBySagaId.put(saga.getId(), executeOne(saga));
        }
        // 3. 批量回读实例状态与步骤快照，组装逐实例结果
        Map<Long, SagaInstance> latestBySagaId = instanceMapper.selectByIdsIgnoreTenant(sagaIds).stream()
                .collect(Collectors.toMap(SagaInstance::getId, Function.identity(), (left, right) -> right));
        Map<Long, List<SagaStep>> stepsBySagaId = stepMapper.selectBySagaInstanceIdsIgnoreTenant(sagaIds).stream()
                .collect(Collectors.groupingBy(SagaStep::getSagaInstanceId));
        for (SagaInstance saga : sagas) {
            SagaAdminExecuteResult execution = new SagaAdminExecuteResult();
            execution.setSagaId(saga.getId());
            SagaInstance latest = latestBySagaId.get(saga.getId());
            execution.setSagaStatus(latest != null ? latest.getSagaStatus() : saga.getSagaStatus());
            execution.setErrorMessage(errorBySagaId.get(saga.getId()));
            execution.setSteps(stepsBySagaId.getOrDefault(saga.getId(), List.of()));
            result.getExecutions().add(execution);
        }
        log.info("Saga 管理端强制重试完成，sagaCount={}，resetStepCount={}",
                result.getExecutions().size(), result.getResetStepCount());
        return result;
    }

    /**
     * 在原操作人上下文中同步推进一个 Saga。
     *
     * <p>只负责上下文切换与推进执行，快照由调用方批量回读，避免逐实例查询。</p>
     *
     * @param saga 跨租户加载的实例
     * @return 推进异常信息；正常推进时返回 null
     */
    private String executeOne(SagaInstance saga) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            HuakeSecurityContextHolder.setContext(operatorContextService.resolveOperatorUser(saga));
            if (!SagaInstanceStatusEnum.isTerminal(saga.getSagaStatus())) {
                // GGXM-2285：管理端强制重试路径的冻结兜底——跨组织管理员可触达冻结组织实例，
                // 抛错按实例记入结果快照（恢复任务已在入口按组织跳过）
                baseCurrencyFreezeService.checkNotFrozenForCurrentOrg();
                sagaExecutor.executeSaga(saga.getId());
            }
            return null;
        } catch (RuntimeException exception) {
            log.error("Saga 管理端强制重试异常，sagaId={}", saga.getId(), exception);
            return exception.getMessage();
        } finally {
            restoreSecurityContext(previous);
        }
    }

    /**
     * 刷新 Saga 修复待处理和滞留指标；监控失败不阻断恢复流程。
     */
    private void refreshMonitoring(LocalDateTime now) {
        try {
            long repairCount = instanceMapper.countRepairRequiredIgnoreTenant();
            long stuckCount = instanceMapper.countStuckRunningIgnoreTenant(
                    now, now.minusMinutes(properties.getStuckAlertMinutes()));
            repairRequiredCount.set(repairCount);
            stuckRunningCount.set(stuckCount);
            if (repairCount > 0 || stuckCount > 0) {
                log.warn("Saga 恢复监控告警，repairRequiredCount={}，stuckRunningCount={}",
                        repairCount, stuckCount);
            }
        } catch (RuntimeException exception) {
            log.warn("Saga 恢复监控指标刷新失败，不影响恢复任务", exception);
        }
    }

    /**
     * 恢复任务进入前的安全上下文。
     */
    private void restoreSecurityContext(SecurityUserInfo previous) {
        if (previous == null) {
            HuakeSecurityContextHolder.clearContext();
        } else {
            HuakeSecurityContextHolder.setContext(previous);
        }
    }
}
