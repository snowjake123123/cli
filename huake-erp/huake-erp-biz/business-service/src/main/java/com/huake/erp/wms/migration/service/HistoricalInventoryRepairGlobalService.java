package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 无参全库补修编排：冻结租户组织范围，逐阶段自动预检并执行现有补修算法。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairGlobalService {

    static final String GLOBAL_LOCK = "wms:inventory-repair:global";
    static final List<Integer> TYPES = List.of(8, 8, 8, 1, 1, 2, 3, 4, 5, 6, 7);
    static final List<Integer> STEPS = List.of(1, 2, 3, 1, 2, 1, 1, 1, 1, 1, 1);
    private final InventoryRepairTaskMapper taskMapper;
    private final HistoricalInventoryRepairTaskService taskService;
    private final HistoricalInventoryRepairScopeService scopeService;
    private final MigrationDigestService digestService;
    private final HistoricalInventoryRepairClosureProofService closureProofService;
    private final HistoricalInventoryRepairCostFlowService costFlowService;
    /**
     * 补修自动编排与子任务派发开关，默认关闭；变更配置后重启生效。
     */
    @Value("${wms.migration.repair.scheduler.enabled:false}")
    private boolean schedulerEnabled;
    /**
     * 无主任务时降低 Redis 与数据库轮询，提交新任务时立即唤醒本实例。
     */
    private volatile long nextIdleCheckNanos;

    /**
     * 无需业务参数，创建全库主任务；运行或待核对任务存在时复用，不重复提交未知写入。
     *
     * @return 全库主任务状态
     */
    public InventoryRepairTaskRespVo run() {
        // 1. 仅要求正常登录；认证组织只标识操作者，不限制全库发现范围。
        SimpleUserInfo user = requireUser();
        if (!RedissonUtil.tryLock(GLOBAL_LOCK, 0, TimeUnit.SECONDS)) {
            InventoryRepairTask active = activeInventoryMaster();
            if (active != null) {
                return response(active);
            }
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        try {
            InventoryRepairTask active = activeInventoryMaster();
            if (active != null) {
                log.info("全库库存补修复用持久化主任务，taskId={}，status={}", active.getId(), active.getStatus());
                return response(active);
            }
            if (activeMaster() != null) {
                // 独立成本仍在运行或待核对时，不创建会改变其库存依据的新库存轮。
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            // 异常旧轮不能靠新根覆盖；核验全部历史人工关闭根的原证明。
            closureProofService.requirePriorClosures();
            // 2. 完整发现成功后固化范围；远程失败或超限均不能当空库完成。
            List<InventoryRepairScope> scopes = scopeService.listScopes();
            InventoryRepairTask master = newMaster(user, scopes);
            taskMapper.insert(master);
            nextIdleCheckNanos = 0L;
            log.info("全库库存补修主任务已入队，taskId={}，scopes={}，stages={}", master.getId(), scopes.size(), types(master).size());
            return response(master);
        } finally {
            RedissonUtil.unlock(GLOBAL_LOCK);
        }
    }

    /**
     * 无参查询最近一次全库主任务，跨组织操作人员看到相同运行结果。
     *
     * @return 最新全库主任务状态
     */
    public InventoryRepairTaskRespVo latest() {
        return latest(false);
    }

    InventoryRepairTaskRespVo latest(boolean cost) {
        SimpleUserInfo user = requireUser();
        InventoryRepairTask master = taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .likeRight(cost, InventoryRepairTask::getRequestKey, "cost-run-")
                .notLikeRight(!cost, InventoryRepairTask::getRequestKey, "cost-run-")
                .eq(cost, InventoryRepairTask::getTenantId, user.getTenantId())
                .eq(cost, InventoryRepairTask::getOrgId, user.getOrgId())
                .eq(cost, InventoryRepairTask::getCreateBy, user.getUserId())
                .orderByDesc(InventoryRepairTask::getId).last("LIMIT 1"));
        if (master == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return response(master);
    }

    /**
     * 轻量查询最近全库任务及当前阶段组织进度，不读取对象审计或计算分类统计。
     *
     * @return 主任务原计数与独立的组织子任务计数；诊断字段保持未计算状态
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public InventoryRepairTaskRespVo progress() {
        return progress(false);
    }

    /**
     * 按独立根种类读取轻量进度，历史阶段表由真实固化范围和已验证移交证书决定。
     *
     * @param cost true为独立成本根，false为库存根
     * @return 当前根及组织进度
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public InventoryRepairTaskRespVo progress(boolean cost) {
        // 1. 在原认证范围内选定对应流程根，阶段身份包含不可变范围与移交证明。
        SimpleUserInfo user = requireUser();
        InventoryRepairTask master = taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .likeRight(cost, InventoryRepairTask::getRequestKey, "cost-run-")
                .notLikeRight(!cost, InventoryRepairTask::getRequestKey, "cost-run-")
                .eq(cost, InventoryRepairTask::getTenantId, user.getTenantId())
                .eq(cost, InventoryRepairTask::getOrgId, user.getOrgId())
                .eq(cost, InventoryRepairTask::getCreateBy, user.getUserId())
                .orderByDesc(InventoryRepairTask::getId).last("LIMIT 1"));
        if (master == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        costFlowService.hydrate(master);
        // 2. 仅装载当前阶段组织进度，避免实时查询触发全量对象诊断。
        InventoryRepairTaskRespVo response = new InventoryRepairTaskRespVo();
        BeanUtils.copyProperties(master, response);
        response.setFinished(master.getStatus() >= 2 && master.getStatus() <= 4);
        // 完成态保留最后一个实际阶段，避免currentStep=11时展示空进度。
        int stage = Math.min(master.getCurrentStep(), types(master).size() - 1);
        response.setStageTasks(taskMapper.selectStageProgress(master.getId(), stage));
        response.setStopRequested(taskMapper.hasStopRequest(master.getId()));
        log.debug("库存补修实时进度已查询，taskId={}，stage={}", master.getId(), stage);
        return response;
    }

    private SimpleUserInfo requireUser() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null || !JHLongUtil.isNotNullOrZero(user.getTenantId())
                || !JHLongUtil.isNotNullOrZero(user.getOrgId()) || !JHLongUtil.isNotNullOrZero(user.getUserId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return user;
    }

    /**
     * 仅显式开启调度后按配置间隔推进；默认五秒一次，无任务时继续空闲退避。
     */
    @Scheduled(fixedDelayString = "${wms.migration.repair.scheduler.fixed-delay-ms:5000}")
    public void advance() {
        if (!schedulerEnabled || System.nanoTime() < nextIdleCheckNanos) {
            return;
        }
        if (!RedissonUtil.tryLock(GLOBAL_LOCK, 0, TimeUnit.SECONDS)) {
            return;
        }
        InventoryRepairTask master = null;
        try {
            master = activeMaster();
            if (master == null) {
                nextIdleCheckNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                return;
            }
            if (!RedissonUtil.tryLock(HistoricalInventoryRepairReconcileService.ADMISSION_LOCK, 0, TimeUnit.SECONDS)) {
                return;
            }
            try {
                if (taskMapper.hasStopRequest(master.getId())) {
                    return;
                }
                costFlowService.hydrate(master);
                costFlowService.validateCostRoot(master);
                costFlowService.requireTailAdmission(master);
                List<InventoryRepairScope> scopes = JSON.parseArray(master.getScopePayload(), InventoryRepairScope.class);
                // 短锁内仅本地编排与归集，停止提交后禁止再创建新子任务。
                advanceMaster(master, scopes);
            } finally {
                RedissonUtil.unlock(HistoricalInventoryRepairReconcileService.ADMISSION_LOCK);
            }
        } catch (RuntimeException exception) {
            if (master != null) {
                if ("REPAIR_COST_HANDOFF_REQUIRED".equals(exception.getMessage())) {
                    master.setErrorCode("REPAIR_COST_HANDOFF_REQUIRED");
                }
                markUncertain(master);
            }
            log.error("全库库存补修编排暂未推进，保留原子任务身份核对", exception);
        } finally {
            RedissonUtil.unlock(GLOBAL_LOCK);
        }
    }

    private InventoryRepairTask activeInventoryMaster() {
        return taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .notLikeRight(InventoryRepairTask::getRequestKey, "cost-run-")
                .in(InventoryRepairTask::getStatus, 0, 1, 5).orderByAsc(InventoryRepairTask::getId).last("LIMIT 1"));
    }

    private InventoryRepairTask activeMaster() {
        // 全库控制记录跨租户读取是明确的运维入口；Mapper 已禁用隐式租户拼接。
        return taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .in(InventoryRepairTask::getStatus, 0, 1, 5).orderByAsc(InventoryRepairTask::getId).last("LIMIT 1"));
    }

    private boolean advanceMaster(InventoryRepairTask master, List<InventoryRepairScope> scopes) {
        // 旧根已到成本边界后显式移交，九个库存阶段已归集；仅有效管理证明允许自然收尾。
        boolean handedOffBoundary = master.isCostHandoffValidated() && master.getCurrentStep() == 9 && master.getCursorId() == 0;
        if (scopes == null || master.getCurrentStep() < 0 || master.getCurrentStep() >= types(master).size() && !handedOffBoundary
                || master.getCursorId() < 0 || !scopes.isEmpty() && master.getCursorId() >= scopes.size()) {
            throw new IllegalStateException("REPAIR_GLOBAL_SCOPE_INVALID");
        }
        int originalStage = master.getCurrentStep();
        long originalCursor = master.getCursorId();
        int originalStatus = master.getStatus();
        String originalError = master.getErrorCode();
        if (master.getStartedAt() == null) {
            master.setStartedAt(LocalDateTime.now());
        }
        boolean progressed;
        if (handedOffBoundary) {
            master.setErrorCode(hasFailedChild(master) ? "REPAIR_GLOBAL_CHILD_FAILED" : null);
            finish(master);
            progressed = true;
        } else if (scopes.isEmpty()) {
            finish(master);
            progressed = true;
        } else {
            // 派发跳过已完成组织补足名额；主游标仍按序归集，计数与游标由同一次CAS提交。
            Map<String, InventoryRepairTask> children = stageChildren(master);
            boolean waitingWindow = prepareWindow(master, scopes, children);
            progressed = advanceCompletedScopes(master, scopes, children);
            if (waitingWindow && master.getCurrentStep() == originalStage) {
                master.setStatus(5);
                master.setErrorCode(hasFailedChild(master) ? "REPAIR_GLOBAL_CHILD_FAILED_WAITING_RECONCILIATION"
                        : "REPAIR_GLOBAL_WAITING_CHILD_RECONCILIATION");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        if (progressed || originalStatus != master.getStatus() || !Objects.equals(originalError, master.getErrorCode())
                || master.getHeartbeatAt() == null || master.getHeartbeatAt().isBefore(now.minusSeconds(30))) {
            master.setHeartbeatAt(now);
            persist(master, originalStage, originalCursor, originalStatus);
        }
        return progressed;
    }

    /**
     * 当前阶段的调度和归集共享同一份元数据快照；终态计数与主游标通过同一次CAS提交。
     */
    private Map<String, InventoryRepairTask> stageChildren(InventoryRepairTask master) {
        // 范围发现已限制组织总数；按阶段前缀读取，避免构造最多两万个IN参数。
        return taskMapper.selectList(new LambdaQueryWrapper<InventoryRepairTask>()
                        .select(InventoryRepairTask::getId, InventoryRepairTask::getTenantId, InventoryRepairTask::getOrgId,
                                InventoryRepairTask::getRequestKey, InventoryRepairTask::getMode, InventoryRepairTask::getStatus,
                                InventoryRepairTask::getRepairType, InventoryRepairTask::getScopePayload,
                                InventoryRepairTask::getScannedCount, InventoryRepairTask::getRepairedCount,
                                InventoryRepairTask::getSkippedCount, InventoryRepairTask::getBlockedCount)
                        .likeRight(InventoryRepairTask::getRequestKey, "global-" + master.getId() + "-" + master.getCurrentStep() + "-")
                        .eq(InventoryRepairTask::getDeleteFlag, 0)).stream()
                .collect(Collectors.toMap(InventoryRepairTask::getRequestKey, Function.identity()));
    }

    /**
     * 已完成组织释放名额，待核对组织仍占名额；新派发任务留待下次快照确认终态。
     */
    private boolean prepareWindow(InventoryRepairTask master, List<InventoryRepairScope> scopes,
                                  Map<String, InventoryRepairTask> children) {
        int start = Math.toIntExact(master.getCursorId());
        int end = scopes.size();
        List<InventoryRepairTask> added = new ArrayList<>();
        int occupied = 0;
        // 先统计全部已派发未结束组织，不能遇到前方空位就忽略后方仍在执行的组织。
        for (int index = start; index < end; index++) {
            InventoryRepairTask prior = scopeChild(children, master, scopes.get(index), index, 0);
            InventoryRepairTask execution = scopeChild(children, master, scopes.get(index), index, 1);
            if (!scopeFinished(prior, execution) && prior != null) {
                occupied++;
            }
        }
        for (int index = start; index < end; index++) {
            InventoryRepairScope scope = scopes.get(index);
            InventoryRepairTask prior = scopeChild(children, master, scopes.get(index), index, 0);
            InventoryRepairTask execution = scopeChild(children, master, scopes.get(index), index, 1);
            if (scopeFinished(prior, execution)) {
                continue;
            }
            if (prior == null) {
                if (occupied >= HistoricalInventoryRepairTaskService.PARALLEL_ORGANIZATIONS) {
                    continue;
                }
                occupied++;
            }
            if (prior == null || execution == null && (prior.getStatus() == 2 || prior.getStatus() == 3)
                    && (prior.getScannedCount() > 0 || prior.getBlockedCount() > 0)) {
                int mode = prior == null ? 0 : 1;
                InventoryRepairSubmitReqVo request = childRequest(master, scope, mode, prior == null ? null : prior.getId());
                request.setRequestKey(windowKey(master, index, mode));
                added.add(taskService.prepareForScope(request, scope, master.getCreateBy(), prior));
            }
        }
        taskService.enqueuePrepared(added);
        return children.values().stream().anyMatch(child -> child.getStatus() == 5);
    }

    /**
     * 仅终态执行、失败预检或明确空预检释放组织名额；缺任务与待核对均不算完成。
     */
    private boolean scopeFinished(InventoryRepairTask prior, InventoryRepairTask execution) {
        if (prior == null) {
            if (execution != null) {
                throw new IllegalStateException("REPAIR_GLOBAL_CHILD_STATUS_INVALID");
            }
            return false;
        }
        if (prior.getStatus() == null || prior.getStatus() < 0 || prior.getStatus() > 5
                || execution != null && (execution.getStatus() == null || execution.getStatus() < 0 || execution.getStatus() > 5
                || prior.getStatus() != 2 && prior.getStatus() != 3)) {
            throw new IllegalStateException("REPAIR_GLOBAL_CHILD_STATUS_INVALID");
        }
        if (execution != null) {
            return execution.getStatus() >= 2 && execution.getStatus() <= 4;
        }
        return prior.getStatus() == 4
                || prior.getStatus() == 2 && prior.getScannedCount() == 0 && prior.getBlockedCount() == 0;
    }

    /**
     * 沿用原子任务幂等键，重启或切换调度方式时不生成第二套任务身份。
     */
    private String windowKey(InventoryRepairTask master, int index, int mode) {
        return "global-" + master.getId() + "-" + master.getCurrentStep() + "-" + index + "-" + mode;
    }

    /**
     * 一次归集同阶段连续完成的组织；缺失、运行中和待核对均构成屏障，不越过空洞或跨阶段使用快照。
     */
    private boolean advanceCompletedScopes(InventoryRepairTask master, List<InventoryRepairScope> scopes,
                                           Map<String, InventoryRepairTask> children) {
        int stage = master.getCurrentStep();
        boolean progressed = false;
        while (master.getCurrentStep() == stage && advanceScope(master, scopes, children)) {
            progressed = true;
        }
        return progressed;
    }

    private boolean advanceScope(InventoryRepairTask master, List<InventoryRepairScope> scopes,
                                 Map<String, InventoryRepairTask> children) {
        InventoryRepairScope scope = scopes.get(Math.toIntExact(master.getCursorId()));
        int index = Math.toIntExact(master.getCursorId());
        InventoryRepairTask precheck = scopeChild(children, master, scope, index, 0);
        InventoryRepairTask execution = scopeChild(children, master, scope, index, 1);
        scopeFinished(precheck, execution);
        if (precheck == null) {
            // 派发统一受动态窗口名额约束，归集不能绕过上限自行创建任务。
            master.setStatus(1);
            return false;
        }
        if (waiting(master, precheck)) {
            return false;
        }
        if (precheck.getStatus() == 4) {
            // 一个范围预检失败不停止其他独立范围；失败原因保留在原子任务及主任务。
            master.setBlockedCount(master.getBlockedCount() + 1);
            master.setErrorCode("REPAIR_GLOBAL_CHILD_FAILED");
            nextScope(master, scopes.size());
            return true;
        }
        if (execution == null && precheck.getStatus() == 2 && precheck.getScannedCount() == 0 && precheck.getBlockedCount() == 0) {
            // 静默窗口内完整预检没有候选，保留预检审计即可，避免再排一个空执行任务。
            nextScope(master, scopes.size());
            return true;
        }
        if (execution == null) {
            // 预检刚完成时等待下一轮批量派发，继续占本组织名额，不复用其他阶段预检。
            master.setStatus(1);
            return false;
        }
        if (waiting(master, execution)) {
            return false;
        }
        addResult(master, execution);
        nextScope(master, scopes.size());
        return true;
    }

    private boolean waiting(InventoryRepairTask master, InventoryRepairTask child) {
        if (child.getStatus() == 0 || child.getStatus() == 1 || child.getStatus() == 5) {
            master.setStatus(child.getStatus() == 5 ? 5 : 1);
            if (child.getStatus() == 5) {
                master.setErrorCode(hasFailedChild(master) ? "REPAIR_GLOBAL_CHILD_FAILED_WAITING_RECONCILIATION"
                        : "REPAIR_GLOBAL_WAITING_CHILD_RECONCILIATION");
            } else if (!hasFailedChild(master)) {
                master.setErrorCode(null);
            }
            // 待核对只查询该子任务，绝不换 key 重发；由原队列查询 WMS 回执恢复。
            return true;
        }
        if (child.getStatus() != 2 && child.getStatus() != 3 && child.getStatus() != 4) {
            throw new IllegalStateException("REPAIR_GLOBAL_CHILD_STATUS_INVALID");
        }
        return false;
    }

    /**
     * 请求键只用于定位；仍核对冻结租户、组织、类型及模式，防止复用快照时丢失原单查身份约束。
     */
    private InventoryRepairTask scopeChild(Map<String, InventoryRepairTask> children, InventoryRepairTask master,
                                           InventoryRepairScope scope, int index, int mode) {
        InventoryRepairTask child = children.get(windowKey(master, index, mode));
        if (child != null && (!Objects.equals(child.getTenantId(), scope.getTenantId())
                || !Objects.equals(child.getOrgId(), scope.getOrgId()) || !Objects.equals(child.getMode(), mode)
                || !Objects.equals(child.getRepairType(), types(master).get(master.getCurrentStep())))) {
            throw new IllegalStateException("REPAIR_GLOBAL_CHILD_STATUS_INVALID");
        }
        return child;
    }

    private InventoryRepairSubmitReqVo childRequest(InventoryRepairTask master, InventoryRepairScope scope, int mode, Long precheckId) {
        InventoryRepairSubmitReqVo request = new InventoryRepairSubmitReqVo();
        request.setOrgId(scope.getOrgId());
        request.setRepairType(types(master).get(master.getCurrentStep()));
        request.setSteps(List.of(steps(master).get(master.getCurrentStep())));
        request.setMode(mode);
        request.setAllOrg(true);
        request.setRequestKey(childKey(master, mode));
        request.setPrecheckTaskId(precheckId);
        return request;
    }

    /**
     * 按根已固化版本选择阶段表，不能因升级改变旧任务下标。
     *
     * @param master 已持久化根任务
     * @return 该根固定的补修类型顺序
     */
    static List<Integer> types(InventoryRepairTask master) {
        if (HistoricalInventoryRepairCostFlowService.isCost(master)) {
            return List.of(6, 6, 7);
        }
        if (master.isCostHandoffValidated() || HistoricalInventoryRepairCostFlowService.inventoryOnly(master)) {
            return TYPES.subList(0, 9);
        }
        return valuationEnabled(master) ? List.of(8, 8, 8, 1, 1, 2, 3, 4, 5, 6, 6, 7) : TYPES;
    }

    /**
     * 新根在专项拆转之前独立预检/执行类型6阶段2的算法订正。
     *
     * @param master 已持久化根任务
     * @return 该根固定的类型内阶段
     */
    static List<Integer> steps(InventoryRepairTask master) {
        if (HistoricalInventoryRepairCostFlowService.isCost(master)) {
            return List.of(2, 1, 1);
        }
        if (master.isCostHandoffValidated() || HistoricalInventoryRepairCostFlowService.inventoryOnly(master)) {
            return STEPS.subList(0, 9);
        }
        return valuationEnabled(master) ? List.of(1, 2, 3, 1, 2, 1, 1, 1, 1, 2, 1, 1) : STEPS;
    }

    private static boolean valuationEnabled(InventoryRepairTask master) {
        List<InventoryRepairScope> scopes = JSON.parseArray(master.getScopePayload(), InventoryRepairScope.class);
        return scopes != null && !scopes.isEmpty() && scopes.stream()
                .allMatch(scope -> Objects.equals(scope.getCostValuationVersion(), 1));
    }

    private String childKey(InventoryRepairTask master, int mode) {
        return windowKey(master, Math.toIntExact(master.getCursorId()), mode);
    }

    private void addResult(InventoryRepairTask master, InventoryRepairTask execution) {
        master.setScannedCount(master.getScannedCount() + execution.getScannedCount());
        master.setRepairedCount(master.getRepairedCount() + execution.getRepairedCount());
        master.setSkippedCount(master.getSkippedCount() + execution.getSkippedCount());
        master.setBlockedCount(master.getBlockedCount() + execution.getBlockedCount());
        if (execution.getStatus() == 4) {
            master.setErrorCode("REPAIR_GLOBAL_CHILD_FAILED");
            if (execution.getBlockedCount() == 0) {
                master.setBlockedCount(master.getBlockedCount() + 1);
            }
        }
    }

    private void nextScope(InventoryRepairTask master, int scopeCount) {
        master.setStatus(1);
        master.setErrorCode(hasFailedChild(master) ? "REPAIR_GLOBAL_CHILD_FAILED" : null);
        master.setCursorId(master.getCursorId() + 1);
        if (master.getCursorId() == scopeCount) {
            master.setCursorId(0L);
            master.setCurrentStep(master.getCurrentStep() + 1);
        }
        if (master.getCurrentStep() == types(master).size()) {
            finish(master);
        }
    }

    private void finish(InventoryRepairTask master) {
        boolean failed = hasFailedChild(master);
        int status = master.getBlockedCount() == 0 ? 2 : failed && master.getRepairedCount() == 0
                && master.getSkippedCount() == 0 ? 4 : 3;
        master.setStatus(status);
        master.setFinishedAt(LocalDateTime.now());
    }

    private void persist(InventoryRepairTask master, int stage, long cursor, int status) {
        master.setUpdateTime(LocalDateTime.now());
        if (taskMapper.update(master, masterCondition(master).eq(InventoryRepairTask::getCurrentStep, stage)
                .eq(InventoryRepairTask::getCursorId, cursor).eq(InventoryRepairTask::getStatus, status)
                .set(InventoryRepairTask::getErrorCode, master.getErrorCode())) != 1) {
            throw new IllegalStateException("REPAIR_GLOBAL_MASTER_CHANGED");
        }
        if (master.getStatus() >= 2 && master.getStatus() <= 4) {
            // 此处 update 已提交，所有修复计数只来源于已结束的执行子任务。
            log.info("全库库存补修已结束，taskId={}，status={}，scanned={}，repaired={}，skipped={}，blocked={}，elapsedMs={}",
                    master.getId(), master.getStatus(), master.getScannedCount(), master.getRepairedCount(),
                    master.getSkippedCount(), master.getBlockedCount(),
                    Duration.between(master.getStartedAt(), master.getFinishedAt()).toMillis());
        }
    }

    private void markUncertain(InventoryRepairTask master) {
        taskMapper.update(null, masterCondition(master).in(InventoryRepairTask::getStatus, 0, 1, 5)
                .set(InventoryRepairTask::getStatus, 5).set(InventoryRepairTask::getHeartbeatAt, LocalDateTime.now())
                .set(InventoryRepairTask::getErrorCode, hasFailedChild(master)
                        ? "REPAIR_GLOBAL_CHILD_FAILED_WAITING_RECONCILIATION"
                        : "REPAIR_COST_HANDOFF_REQUIRED".equals(master.getErrorCode()) ? master.getErrorCode()
                        : "REPAIR_GLOBAL_ORCHESTRATION_WAITING_RECONCILIATION"));
    }

    private boolean hasFailedChild(InventoryRepairTask master) {
        return master.getErrorCode() != null && master.getErrorCode().startsWith("REPAIR_GLOBAL_CHILD_FAILED");
    }

    private LambdaUpdateWrapper<InventoryRepairTask> masterCondition(InventoryRepairTask master) {
        return new LambdaUpdateWrapper<InventoryRepairTask>().eq(InventoryRepairTask::getId, master.getId())
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getTenantId, master.getTenantId())
                .eq(InventoryRepairTask::getOrgId, master.getOrgId());
    }

    private InventoryRepairTask newMaster(SimpleUserInfo user, List<InventoryRepairScope> scopes) {
        InventoryRepairTask master = new InventoryRepairTask();
        master.setTenantId(user.getTenantId());
        master.setOrgId(user.getOrgId());
        master.setCreateBy(user.getUserId());
        master.setUpdateBy(user.getUserId());
        master.setCreateTime(LocalDateTime.now());
        master.setUpdateTime(master.getCreateTime());
        master.setDeleteFlag(0);
        master.setRepairType(0);
        master.setMode(1);
        master.setRequestKey("global-run-" + digestService.digestPayload(LocalDateTime.now().toString()));
        scopes.forEach(scope -> {
            scope.setInventoryOnlyVersion(1);
            scope.setCostValuationVersion(null);
        });
        master.setScopePayload(JSON.toJSONString(scopes));
        master.setRequestDigest(digestService.digestPayload(master.getScopePayload()));
        master.setStatus(0);
        master.setCurrentStep(0);
        master.setCursorId(0L);
        master.setScannedCount(0L);
        master.setRepairedCount(0L);
        master.setSkippedCount(0L);
        master.setBlockedCount(0L);
        return master;
    }

    InventoryRepairTaskRespVo response(InventoryRepairTask master) {
        costFlowService.hydrate(master);
        InventoryRepairTaskRespVo response = new InventoryRepairTaskRespVo();
        BeanUtils.copyProperties(master, response);
        response.setStopRequested(taskMapper.hasStopRequest(master.getId()));
        response.setFinished(master.getStatus() >= 2 && master.getStatus() <= 4);
        taskService.enrichIssueStats(response);
        return response;
    }
}
