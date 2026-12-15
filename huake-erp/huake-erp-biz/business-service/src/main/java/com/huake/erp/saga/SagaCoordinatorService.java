package com.huake.erp.saga;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.SagaErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Saga 登记服务。
 *
 * <p>必须在业务单据状态推进的本地事务内调用。实例与全部步骤同时落库后才允许事务提交后
 * 驱动执行，因而任何远程写请求都拥有稳定的 operationId 和不可变请求报文。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaCoordinatorService extends ServiceImpl<SagaInstanceMapper, SagaInstance> {

    @Resource
    private SagaStepService stepService;

    @Resource
    private SagaStepMapper stepMapper;

    /**
     * 在当前业务事务内登记一个完整 Saga。
     *
     * @param command 包含业务快照和步骤定义的登记命令
     * @return 已登记或幂等复用的 Saga 实例
     */
    @Transactional(rollbackFor = Exception.class)
    public SagaInstance register(SagaRegisterCommand command) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<SagaStepCommand> commands = validateAndSortSteps(command);
        String activeBusinessKey = buildActiveBusinessKey(command);
        SagaInstance existing = baseMapper.selectByActiveKey(activeBusinessKey, user.getOrgId());
        String sagaDigest = buildSagaDigest(command, commands);
        if (existing != null) {
            if (sagaDigest.equals(existing.getSagaPayloadDigest())) {
                return existing;
            }
            throw new ServiceException(SagaErrorCode.ACTIVE_CONFLICT);
        }

        Long sagaId = IdWorker.getId();
        List<SagaStep> steps = buildSteps(sagaId, commands, user);
        archiveTerminalOperationIds(steps);
        SagaInstance saga = buildSaga(command, sagaId, activeBusinessKey, sagaDigest, steps.size(), user);
        try {
            save(saga);
        } catch (DuplicateKeyException exception) {
            return reuseConcurrentSaga(activeBusinessKey, sagaDigest, user.getOrgId(), exception);
        }
        // 实例插入成功后再批量保存步骤；步骤唯一键冲突必须抛出并回滚整个登记事务。
        stepService.saveBatch(steps);
        log.info("Saga 已登记，sagaId={}，eventType={}，businessId={}，stepCount={}",
                sagaId, command.getBusinessEventType(), command.getBusinessId(), steps.size());
        return saga;
    }

    /**
     * 归档终态失败 Saga 占用的操作号，保证业务失败后能按稳定操作号重新登记。
     *
     * <p>业务操作号按单据稳定生成，且 WMS 对业务拒绝（REJECTED）的操作号支持同号重新执行；
     * 但终态失败实例的旧步骤行仍占用 uk_ten_org_saga_operation 唯一键，直接重新登记会
     * 唯一键冲突回滚。仅归档终态且非成功的实例；成功实例或活动实例的操作号被重复登记
     * 说明业务缺陷或并发冲突，保持抛错回滚。</p>
     *
     * @param steps 本次待登记的步骤行
     */
    private void archiveTerminalOperationIds(List<SagaStep> steps) {
        List<String> operationIds = steps.stream()
                .map(SagaStep::getOperationId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (operationIds.isEmpty()) {
            return;
        }
        List<SagaStep> conflicts = stepMapper.selectByOperationIds(operationIds);
        if (conflicts.isEmpty()) {
            return;
        }
        Set<Long> sagaIds = conflicts.stream().map(SagaStep::getSagaInstanceId)
                .collect(Collectors.toSet());
        Map<Long, SagaInstance> sagaById = listByIds(sagaIds).stream()
                .collect(Collectors.toMap(SagaInstance::getId, Function.identity()));
        List<Long> archiveIds = new ArrayList<>();
        for (SagaStep conflict : conflicts) {
            SagaInstance saga = sagaById.get(conflict.getSagaInstanceId());
            if (saga == null || !SagaInstanceStatusEnum.isTerminal(saga.getSagaStatus())
                    || SagaInstanceStatusEnum.COMPLETED.getValue().equals(saga.getSagaStatus())) {
                throw new ServiceException(SagaErrorCode.ACTIVE_CONFLICT);
            }
            archiveIds.add(conflict.getId());
        }
        stepMapper.archiveOperationIds(archiveIds);
        log.info("已归档终态失败 Saga 的操作号，释放唯一键供重新登记，行数={}，旧sagaIds={}",
                archiveIds.size(), sagaIds);
    }

    /**
     * 处理活动业务键并发竞争。
     *
     * <p>只有并发方已经登记了完全相同的 Saga 才按幂等成功返回。若摘要不同，或重复键并非
     * 活动业务键导致，则继续抛出冲突，避免把不完整登记误判为成功。</p>
     *
     * @param activeBusinessKey 活动业务门禁键
     * @param sagaDigest 本次 Saga 定义摘要
     * @param orgId 组织 ID
     * @param cause 原始唯一键异常
     * @return 并发方已登记的相同 Saga
     */
    private SagaInstance reuseConcurrentSaga(String activeBusinessKey, String sagaDigest, Long orgId,
                                                DuplicateKeyException cause) {
        SagaInstance existing = baseMapper.selectByActiveKeyCurrent(activeBusinessKey, orgId);
        if (existing != null && sagaDigest.equals(existing.getSagaPayloadDigest())) {
            log.info("Saga 并发登记幂等复用，sagaId={}，activeBusinessKey={}",
                    existing.getId(), activeBusinessKey);
            return existing;
        }
        log.warn("Saga 并发登记冲突，activeBusinessKey={}", activeBusinessKey, cause);
        throw new ServiceException(SagaErrorCode.ACTIVE_CONFLICT);
    }

    /**
     * 判断业务单据是否存在活动 Saga。
     *
     * @param businessType 业务单据类型
     * @param rootBusinessId 根业务单据 ID
     * @return 是否仍在处理
     */
    public boolean existsActiveSaga(Integer businessType, Long rootBusinessId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return !baseMapper.selectActiveByBusinessRoot(businessType, rootBusinessId, user.getOrgId()).isEmpty();
    }

    /**
     * 批量判断业务单据是否存在活动 Saga，避免批量入口逐条查询。
     *
     * @param businessType 业务单据类型
     * @param rootBusinessIds 根业务单据 ID 列表
     * @return 是否存在活动 Saga
     */
    public boolean existsActiveSaga(Integer businessType, List<Long> rootBusinessIds) {
        if (rootBusinessIds == null || rootBusinessIds.isEmpty()) {
            return false;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return !baseMapper.selectActiveByBusinessRoots(businessType, rootBusinessIds, user.getOrgId()).isEmpty();
    }

    /**
     * 批量判断业务单据是否存在活动 Saga，排除指定实例自身。
     *
     * <p>撤回类 Saga 执行中清理下游单据时，活动检查不能把当前实例当作拦截方，
     * 否则撤回完成步骤会被自己登记的活动门禁确定性阻塞。</p>
     *
     * @param businessType 业务单据类型
     * @param rootBusinessIds 根业务单据 ID 列表
     * @param excludeSagaId 需要排除的 Saga 实例 ID
     * @return 是否存在活动 Saga
     */
    public boolean existsActiveSaga(Integer businessType, List<Long> rootBusinessIds, Long excludeSagaId) {
        if (rootBusinessIds == null || rootBusinessIds.isEmpty()) {
            return false;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return !baseMapper.selectActiveByBusinessRootsExcludeId(businessType, rootBusinessIds,
                user.getOrgId(), excludeSagaId).isEmpty();
    }

    /**
     * 批量判断业务单据是否存在活动 Saga，排除指定实例集合自身。
     *
     * <p>作废/关闭业务事务在同一事务内先登记 REVOKE 冲销 Saga 再清理下游单据，
     * 活动门禁不能把本事务刚登记的实例当作拦截方，传入本事务登记的实例 ID 集合排除；
     * 普通入口传空集合，语义不变。</p>
     *
     * @param businessType 业务单据类型
     * @param rootBusinessIds 根业务单据 ID 列表
     * @param excludeSagaIds 需要排除的 Saga 实例 ID 集合；空集合不排除任何实例
     * @return 是否存在活动 Saga
     */
    public boolean existsActiveSaga(Integer businessType, List<Long> rootBusinessIds, List<Long> excludeSagaIds) {
        if (rootBusinessIds == null || rootBusinessIds.isEmpty()) {
            return false;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return !baseMapper.selectActiveByBusinessRootsExcludeIds(businessType, rootBusinessIds,
                user.getOrgId(), excludeSagaIds).isEmpty();
    }

    /**
     * 校验并排序显式步骤定义。
     *
     * <p>新底座不推断步骤号、步骤类型或业务完成处理器，防止遗漏定义后形成不可恢复的半流程。</p>
     *
     * @param command Saga 登记命令
     * @return 按阶段与步骤号排序的步骤
     */
    private List<SagaStepCommand> validateAndSortSteps(SagaRegisterCommand command) {
        if (command == null || command.getBusinessEventType() == null
                || command.getBusinessEventType().isBlank() || command.getBusinessType() == null
                || command.getBusinessId() == null || command.getRootBusinessId() == null) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
        List<SagaStepCommand> steps = command == null || command.getSteps() == null
                ? new ArrayList<>() : new ArrayList<>(command.getSteps());
        if (steps.isEmpty()) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
        Set<String> positions = new HashSet<>();
        Set<Integer> forwardStepNos = new HashSet<>();
        for (SagaStepCommand step : steps) {
            validateStep(step, positions, forwardStepNos);
        }
        validateDependencies(steps, forwardStepNos);
        steps.sort(Comparator.comparing(this::phaseOf).thenComparing(SagaStepCommand::getStepNo));
        return steps;
    }

    /**
     * 校验单个步骤的必填定义。
     */
    private void validateStep(SagaStepCommand step, Set<String> positions, Set<Integer> forwardStepNos) {
        if (step == null) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
        int phase = phaseOf(step);
        boolean forward = SagaStepPhaseEnum.FORWARD.getValue().equals(phase);
        boolean compensation = SagaStepPhaseEnum.COMPENSATION.getValue().equals(phase);
        if (step.getStepNo() == null || step.getStepNo() <= 0 || (!forward && !compensation)
                || step.getStepType() == null || !validFailurePolicy(step.getFailurePolicy())
                || (step.getCriticalFlag() != null && step.getCriticalFlag() != 0 && step.getCriticalFlag() != 1)
                || !positions.add(phase + "|" + step.getStepNo())) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
        if (forward) {
            forwardStepNos.add(step.getStepNo());
        }
        boolean remote = SagaStepTypeEnum.REMOTE.getValue().equals(step.getStepType());
        boolean local = SagaStepTypeEnum.LOCAL.getValue().equals(step.getStepType());
        if ((!remote && !local) || (remote && (step.getActionType() == null
                 || step.getTargetService() == null || step.getTargetService().isBlank()
                 || (step.getRequest() == null && step.getOperationId() == null)
                 || (forward && (step.getExecutorKey() == null || step.getExecutorKey().isBlank()))
                 || step.getQueryExecutorKey() == null || step.getQueryExecutorKey().isBlank()))
                || (remote && !hasStableOperationId(step))
                || (remote && (step.getFactLevel() == null || step.getFactLevel().isBlank()))
                || (local && (step.getHandlerKey() == null || step.getHandlerKey().isBlank()))) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
        if (compensation && remote && (step.getCompensationExecutorKey() == null
                || step.getCompensationExecutorKey().isBlank())) {
            throw new ServiceException(SagaErrorCode.COMPENSATION_UNSUPPORTED);
        }
        if ((forward && step.getCompensatesStepNo() != null)
                || (compensation && (!Objects.equals(step.getCompensatesStepNo(), step.getStepNo())
                || Integer.valueOf(1).equals(step.getCriticalFlag())))) {
            throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
        }
    }

    /**
     * 校验远程步骤在登记时已经拥有稳定操作号。
     */
    private boolean hasStableOperationId(SagaStepCommand step) {
        String operationId = step.getRequest() == null
                ? step.getOperationId() : requestOperationId(step.getRequest());
        return operationId != null && !operationId.isBlank();
    }

    /**
     * 校验依赖和补偿引用只指向已定义的正向步骤。
     */
    private void validateDependencies(List<SagaStepCommand> steps, Set<Integer> forwardStepNos) {
        int expectedStepNo = 1;
        Map<Integer, SagaStepCommand> forwardSteps = new HashMap<>();
        Set<Integer> compensationStepNos = new HashSet<>();
        for (SagaStepCommand step : steps) {
            if (SagaStepPhaseEnum.FORWARD.getValue().equals(phaseOf(step))) {
                forwardSteps.put(step.getStepNo(), step);
            } else {
                compensationStepNos.add(step.getStepNo());
            }
        }
        for (Integer stepNo : forwardStepNos.stream().sorted().toList()) {
            if (stepNo != expectedStepNo++) {
                throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
            }
        }
        for (SagaStepCommand step : steps) {
            boolean forward = SagaStepPhaseEnum.FORWARD.getValue().equals(phaseOf(step));
            if ((forward && step.getDependsOnStepNo() != null
                    && !forwardStepNos.contains(step.getDependsOnStepNo()))
                    || (!forward && step.getDependsOnStepNo() != null
                    && (!compensationStepNos.contains(step.getDependsOnStepNo())
                    || step.getDependsOnStepNo() <= step.getStepNo()))
                    || (step.getCompensatesStepNo() != null
                    && !forwardStepNos.contains(step.getCompensatesStepNo()))) {
                throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
            }
            if (SagaStepPhaseEnum.COMPENSATION.getValue().equals(phaseOf(step))) {
                SagaStepCommand compensatedForwardStep = forwardSteps.get(step.getCompensatesStepNo());
                if (compensatedForwardStep == null
                        || SagaFactLevelEnum.isIrreversible(compensatedForwardStep.getFactLevel())
                        || sameOperationId(step, compensatedForwardStep)) {
                    throw new ServiceException(SagaErrorCode.COMPENSATION_UNSUPPORTED);
                }
            }
            if (forward
                    && step.getDependsOnStepNo() != null
                    && step.getDependsOnStepNo() >= step.getStepNo()) {
                throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
            }
        }
    }

    /**
     * 补偿请求必须使用独立的 operationId，避免把反向动作误认为正向重试。
     */
    private boolean sameOperationId(SagaStepCommand compensation, SagaStepCommand forward) {
        String compensationOperationId = compensation.getRequest() == null
                ? compensation.getOperationId() : requestOperationId(compensation.getRequest());
        String forwardOperationId = forward.getRequest() == null
                ? forward.getOperationId() : requestOperationId(forward.getRequest());
        return compensationOperationId != null && compensationOperationId.equals(forwardOperationId);
    }

    /**
     * 从任意远程请求的冻结 JSON 中读取标准 operationId 字段。
     */
    private String requestOperationId(Object request) {
        if (request == null) {
            return null;
        }
        return JSON.parseObject(JSON.toJSONString(request)).getString("operationId");
    }

    /**
     * 判断失败策略是否为底座支持的稳定枚举值。
     */
    private boolean validFailurePolicy(Integer failurePolicy) {
        return failurePolicy != null && (SagaCompensationPolicyEnum.AUTO_COMPENSATE.getValue().equals(failurePolicy)
                || SagaCompensationPolicyEnum.RETRY_ONLY.getValue().equals(failurePolicy)
                || SagaCompensationPolicyEnum.NO_COMPENSATION.getValue().equals(failurePolicy)
                || SagaCompensationPolicyEnum.MANUAL.getValue().equals(failurePolicy));
    }

    /**
     * 按冻结命令构造步骤记录及依赖关系。
     */
    private List<SagaStep> buildSteps(Long sagaId, List<SagaStepCommand> commands, SimpleUserInfo user) {
        LocalDateTime now = LocalDateTime.now();
        Map<String, Long> stepIds = new HashMap<>();
        for (SagaStepCommand command : commands) {
            stepIds.put(stepKey(phaseOf(command), command.getStepNo()), IdWorker.getId());
        }
        List<SagaStep> result = new ArrayList<>();
        for (SagaStepCommand command : commands) {
            SagaStep step = new SagaStep();
            int stepNo = command.getStepNo();
            int phase = phaseOf(command);
            Long id = stepIds.get(stepKey(phase, stepNo));
            step.setId(id);
            step.setSagaInstanceId(sagaId);
            step.setStepNo(stepNo);
            step.setStepPhase(phase);
            step.setStepType(command.getStepType());
            step.setTargetService(command.getTargetService());
            step.setExecutorKey(command.getExecutorKey());
            step.setQueryExecutorKey(command.getQueryExecutorKey());
            step.setCompensationExecutorKey(command.getCompensationExecutorKey());
            step.setFactLevel(command.getFactLevel());
            step.setFailureHandlerKey(command.getFailureHandlerKey());
            if (step.getFactLevel() == null || step.getFactLevel().isBlank()) {
                step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
            }
            step.setDependsOnStepId(command.getDependsOnStepNo() == null ? null
                    : stepIds.get(stepKey(phase, command.getDependsOnStepNo())));
            step.setCompensatesStepId(command.getCompensatesStepNo() == null ? null
                    : stepIds.get(stepKey(SagaStepPhaseEnum.FORWARD.getValue(), command.getCompensatesStepNo())));
            step.setCriticalFlag(command.getCriticalFlag() == null ? 0 : command.getCriticalFlag());
            step.setFailurePolicy(command.getFailurePolicy() == null
                    ? SagaCompensationPolicyEnum.MANUAL.getValue() : command.getFailurePolicy());
            step.setHandlerKey(command.getHandlerKey());
            step.setHandlerPayload(command.getHandlerPayload());
            step.setActionType(command.getActionType());
            step.setOperationId(command.getOperationId());
            step.setEffectiveAt(command.getEffectiveAt());
            if (command.getRequest() != null) {
                String requestOperationId = requestOperationId(command.getRequest());
                if (command.getOperationId() != null
                        && !Objects.equals(command.getOperationId(), requestOperationId)) {
                    throw new ServiceException(SagaErrorCode.DEFINITION_INVALID);
                }
                String requestPayload = JSON.toJSONString(command.getRequest());
                step.setOperationId(requestOperationId);
                step.setRequestPayload(requestPayload);
                step.setRequestDigest(DigestUtil.sha256Hex(requestPayload));
                step.setEffectiveAt(JSON.parseObject(requestPayload).getObject("effectiveAt", LocalDateTime.class));
            }
            step.setStepStatus(phase == SagaStepPhaseEnum.COMPENSATION.getValue()
                    ? SagaStepStatusEnum.COMPENSATION_READY.getValue() : SagaStepStatusEnum.READY.getValue());
            step.setRetryCount(0);
            step.setVersion(0L);
            step.setDeleteFlag(0);
            step.setCreateTime(now);
            step.setUpdateTime(now);
            step.setCreateBy(user.getUserId());
            step.setUpdateBy(user.getUserId());
            step.setOrgId(user.getOrgId());
            step.setTenantId(user.getTenantId());
            result.add(step);
        }
        return result;
    }

    /**
     * 以阶段和步骤号构造登记期间的稳定引用键。
     */
    private String stepKey(int phase, int stepNo) {
        return phase + ":" + stepNo;
    }

    /**
     * 构造实例记录。
     */
    private SagaInstance buildSaga(SagaRegisterCommand command, Long sagaId, String activeBusinessKey,
                                      String sagaDigest, int stepCount, SimpleUserInfo user) {
        LocalDateTime now = LocalDateTime.now();
        SagaInstance saga = new SagaInstance();
        saga.setId(sagaId);
        saga.setBusinessEventType(command.getBusinessEventType());
        saga.setBusinessType(command.getBusinessType());
        saga.setBusinessId(command.getBusinessId());
        saga.setRootBusinessId(command.getRootBusinessId());
        saga.setBusinessCode(command.getBusinessCode());
        saga.setSagaCode(command.getSagaCode() == null ? "ERP-SAGA-" + sagaId : command.getSagaCode());
        saga.setSagaPayloadDigest(sagaDigest);
        saga.setSagaStatus(SagaInstanceStatusEnum.FORWARD_RUNNING.getValue());
        saga.setRollbackRequested(0);
        saga.setActiveBusinessKey(activeBusinessKey);
        saga.setOldStatePayload(command.getOldStateJson());
        saga.setStepCount(stepCount);
        saga.setRetryCount(0);
        saga.setVersion(0L);
        saga.setDeleteFlag(0);
        saga.setCreateTime(now);
        saga.setUpdateTime(now);
        saga.setCreateBy(user.getUserId());
        saga.setUpdateBy(user.getUserId());
        saga.setOrgId(user.getOrgId());
        saga.setTenantId(user.getTenantId());
        return saga;
    }

    /**
     * 计算登记命令的稳定摘要。
     */
    private String buildSagaDigest(SagaRegisterCommand command, List<SagaStepCommand> steps) {
        String prefix = command.getBusinessEventType() + "|" + command.getBusinessType() + "|"
                + command.getBusinessId() + "|" + command.getRootBusinessId() + "|" + command.getBusinessCode();
        String mutexKey = command.getBusinessMutexKey();
        if (mutexKey != null && !mutexKey.isBlank()) {
            prefix += "|" + mutexKey;
        }
        return DigestUtil.sha256Hex(prefix + "|" + command.getOldStateJson() + "|" + JSON.toJSONString(steps));
    }

    /**
     * 计算单据活动门禁键；显式业务互斥键仅用于需要跨事件互斥的流程。
     */
    private String buildActiveBusinessKey(SagaRegisterCommand command) {
        String mutexKey = command.getBusinessMutexKey();
        String scope = mutexKey == null || mutexKey.isBlank()
                ? command.getBusinessEventType() + "|" + command.getBusinessType() + "|"
                + command.getBusinessId() + "|" + command.getRootBusinessId()
                : "MUTEX|" + mutexKey;
        return DigestUtil.sha256Hex(scope);
    }

    /**
     * 计算步骤阶段。
     */
    private int phaseOf(SagaStepCommand command) {
        return command.getStepPhase() == null ? SagaStepPhaseEnum.FORWARD.getValue() : command.getStepPhase();
    }

}
