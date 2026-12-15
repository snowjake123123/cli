package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairReconcileMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.dao.MigrationCostValuationIntentMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairPageClosure;
import com.huake.erp.wms.migration.model.InventoryRepairReconcileAudit;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 在调度锁保护下核对任务账，并以单一本地事务CAS收尾及保存管理审计。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairReconcilePersistService {
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final InventoryRepairReconcileMapper reconcileMapper;
    private final HistoricalInventoryRepairReconcilePlanner planner;
    private final MigrationDigestService digestService;
    @Resource
    private MigrationCostValuationIntentMapper valuationIntentMapper;

    /**
     * 原创建人且原租户组织认证后重新核对，任何CAS或管理审计失败均整笔回滚。
     *
     * @param request 原任务ID、动作、核对摘要及收尾原因
     * @param user    当前认证用户
     * @return 核对与收尾结果，阻塞时不写任务或审计
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairReconcileRespVo reconcile(InventoryRepairReconcileReqVo request, SimpleUserInfo user) {
        return reconcile(request, user, List.of());
    }

    /**
     * 后继成本轮推进前重验正规关闭前驱；只核原证明，不回调流程绑定，避免递归核验整条历史链。
     *
     * @param root 已由成本流程核对同来源完整身份的前驱根
     * @return 原关闭证明、停止证书、任务审计及未知意图均通过；普通失败标记不通过
     */
    @Transactional(readOnly = true, rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean closedCostPredecessor(InventoryRepairTask root) {
        log.debug("开始核验独立成本关闭前驱，rootTaskId={}", root.getId());
        // 1. 普通失败、库存根和未完成收尾不属于关闭前驱证明。
        if (!HistoricalInventoryRepairCostFlowService.isCost(root) || !Objects.equals(root.getRepairType(), 0)
                || !Objects.equals(root.getMode(), 1) || !Objects.equals(root.getDeleteFlag(), 0)
                || !Objects.equals(root.getStatus(), 4) || !"REPAIR_OPERATOR_CLOSED".equals(root.getErrorCode())
                || root.getFinishedAt() == null) {
            return false;
        }
        List<InventoryRepairTask> tasks = relatedTasks(root);
        List<Long> ids = tasks.stream().map(InventoryRepairTask::getId).toList();
        if (tasks.isEmpty() || tasks.stream().anyMatch(task -> !List.of(2, 3, 4).contains(task.getStatus())
                || task.getFinishedAt() == null)) {
            return false;
        }
        List<InventoryRepairItem> proofs = reconcileMapper.selectClosureProofs(List.of(root.getId()));
        if (proofs.size() != 1) {
            return false;
        }
        InventoryRepairReconcileRespVo report = new InventoryRepairReconcileRespVo();
        report.setIssues(new ArrayList<>());
        report.setClosed(false);
        // 2. 关闭证明绑定完整原任务前像及当前业务审计，删除成员、改游标/计数或改摘要均会失效。
        planner.applyClosureProof(report, root, tasks, reconcileMapper.selectAuditStats(ids), proofs.get(0));
        decorateStop(report, root, false);
        boolean valid = Boolean.TRUE.equals(report.getClosed()) && report.getIssues().isEmpty()
                && valuationIntentMapper.pendingForRoot(root.getId()) == 0
                && taskMapper.selectCount(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getDeleteFlag, 0).in(InventoryRepairTask::getStatus, 0, 1, 5)
                .in(InventoryRepairTask::getPrecheckTaskId, ids).notIn(InventoryRepairTask::getId, ids)) == 0;
        log.debug("独立成本关闭前驱核验完成，rootTaskId={}，valid={}", root.getId(), valid);
        return valid;
    }

    /**
     * WMS取消回执已经提交后，重新认证并按完整原任务快照收尾；任何不匹配继续阻止关闭。
     *
     * @param request 明确申请action1的原任务及原因
     * @param user    原根任务创建人
     * @param seals   仅内部控制面取得的永久取消证明，不能由HTTP调用方传入
     * @return 原主子任务是否已原子关闭
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairReconcileRespVo closeSealedPages(InventoryRepairReconcileReqVo request, SimpleUserInfo user,
                                                           List<InventoryRepairPageClosure> seals) {
        if (!Objects.equals(request.getAction(), 1)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return reconcile(request, user, seals);
    }

    private InventoryRepairReconcileRespVo reconcile(InventoryRepairReconcileReqVo request, SimpleUserInfo user,
                                                     List<InventoryRepairPageClosure> seals) {
        // 1. 指定全库子任务时追溯原主任务，禁止只关闭子任务留下活动主任务继续派发。
        InventoryRepairTask root = authorizedRoot(request.getTaskId(), user);
        List<InventoryRepairTask> tasks = relatedTasks(root);
        List<Long> ids = tasks.stream().map(InventoryRepairTask::getId).toList();
        List<InventoryRepairReconcileAudit> audits = reconcileMapper.selectAuditStats(ids);
        InventoryRepairReconcileRespVo report = planner.inspect(root, tasks, audits);
        report.setTaskId(request.getTaskId());
        List<InventoryRepairItem> proofs = reconcileMapper.selectClosureProofs(List.of(root.getId()));
        if (proofs.size() == 1) {
            planner.applyClosureProof(report, root, tasks, audits, proofs.get(0));
        }
        if (taskMapper.selectCount(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getDeleteFlag, 0).in(InventoryRepairTask::getStatus, 0, 1, 5)
                .in(InventoryRepairTask::getPrecheckTaskId, ids).notIn(InventoryRepairTask::getId, ids)) > 0) {
            planner.issue(report, root.getId(), "REPAIR_RECONCILE_EXTERNAL_DEPENDENT");
        }
        planner.inspectPrecheckResume(report, tasks, request.getTaskId());
        decorateStop(report, root, false);
        applySeals(report, tasks, seals);
        // 新流程可能已经在WMS订正但ERP尚未提交；不能以本地回滚/零审计证明可关闭。
        boolean algorithmRoot = Objects.equals(root.getRepairType(), 0)
                ? HistoricalInventoryRepairCostFlowService.isCost(root)
                || HistoricalInventoryRepairGlobalService.types(root).size() > HistoricalInventoryRepairGlobalService.TYPES.size()
                : Objects.equals(root.getRepairType(), 6) && List.of(2).equals(
                JSON.parseObject(root.getScopePayload(), InventoryRepairSubmitReqVo.class).getSteps());
        if (algorithmRoot && valuationIntentMapper.pendingForRoot(root.getId()) > 0) {
            planner.issue(report, root.getId(), "REPAIR_COST_VALUATION_PENDING_RECONCILIATION");
        }
        if (request.getAction() != 1 || Boolean.TRUE.equals(report.getClosed()) || !Boolean.TRUE.equals(report.getCanClose())) {
            return report;
        }
        // action=1已明确申请收尾；使用调度锁内刚核实的完整证据，不依赖两次HTTP请求之间的旧摘要。
        // 原调用方即使仍携带expectedDigest，也只按本次证据判断；管理审计记录本次真实摘要。
        // 2. 仅改活动任务元数据；状态、身份、原游标及计数作为批量CAS前像。
        List<InventoryRepairTask> active = tasks.stream().filter(t -> List.of(0, 1, 5).contains(t.getStatus())).toList();
        if (reconcileMapper.closeTasks(active, user.getUserId()) != active.size()) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        saveClosureAudit(root, tasks, request, report, user.getUserId(), seals);
        List<InventoryRepairTask> after = taskMapper.selectList(new LambdaQueryWrapper<InventoryRepairTask>()
                .in(InventoryRepairTask::getId, ids).eq(InventoryRepairTask::getDeleteFlag, 0).orderByAsc(InventoryRepairTask::getId));
        if (after.size() != tasks.size() || after.stream().anyMatch(t -> List.of(0, 1, 5).contains(t.getStatus()))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        InventoryRepairTask afterRoot = after.stream().filter(task -> Objects.equals(task.getId(), root.getId()))
                .findFirst().orElseThrow(() -> new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR));
        List<InventoryRepairItem> savedProofs = reconcileMapper.selectClosureProofs(List.of(root.getId()));
        List<InventoryRepairReconcileAudit> afterAudits = reconcileMapper.selectAuditStats(ids);
        InventoryRepairReconcileRespVo verified = planner.inspect(afterRoot, after, afterAudits);
        if (savedProofs.size() == 1) {
            planner.applyClosureProof(verified, afterRoot, after, afterAudits, savedProofs.get(0));
        }
        if (!Boolean.TRUE.equals(verified.getClosed())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        report.setTasks(verified.getTasks());
        report.setClosed(true);
        report.setCanClose(false);
        report.setStopState(4);
        log.info("库存补修任务人工收尾已准备提交，rootTaskId={}，operatorId={}，closedTasks={}，digest={}",
                root.getId(), user.getUserId(), active.size(), report.getEvidenceDigest());
        return report;
    }

    /**
     * 取消只消除原执行页的未知结果问题，不豁免审计、计数、外部依赖或任何身份变化。
     */
    private void applySeals(InventoryRepairReconcileRespVo report, List<InventoryRepairTask> tasks,
                            List<InventoryRepairPageClosure> seals) {
        if (seals.isEmpty()) {
            return;
        }
        List<Long> proven = tasks.stream().filter(task -> List.of(3, 4, 5, 8).contains(task.getRepairType())
                && Objects.equals(task.getMode(), 1) && Objects.equals(task.getStatus(), 5)
                && task.getFinishedAt() == null && seals.stream().anyMatch(seal -> Objects.equals(seal.taskId(), task.getId())
                && Objects.equals(seal.taskDigest(), digestService.digest(task)) && seal.receiptDigest() != null
                && seal.receiptDigest().matches("[a-f0-9]{64}"))).map(InventoryRepairTask::getId).toList();
        report.getIssues().removeIf(issue -> "REPAIR_RECONCILE_REMOTE_RESULT_UNPROVEN".equals(issue.getCode())
                && proven.contains(issue.getSourceId()));
        report.setCanClose(!Boolean.TRUE.equals(report.getClosed()) && report.getIssues().isEmpty()
                && tasks.stream().anyMatch(task -> List.of(0, 1, 5).contains(task.getStatus())));
        report.setEvidenceDigest(digestService.digest(Map.of("localEvidenceDigest", report.getEvidenceDigest(),
                "remotePageClosures", seals)));
    }

    InventoryRepairTask authorizedRoot(Long id, SimpleUserInfo user) {
        InventoryRepairTask selected = taskMapper.selectById(id);
        if (selected == null || !Objects.equals(selected.getDeleteFlag(), 0)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        InventoryRepairTask root = selected;
        if (!Objects.equals(selected.getRepairType(), 0)
                && selected.getRequestKey() != null && selected.getRequestKey().startsWith("global-")) {
            String[] key = selected.getRequestKey().split("-");
            if (key.length != 5 || !key[1].matches("[1-9][0-9]{0,18}")) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            root = taskMapper.selectById(Long.valueOf(key[1]));
            if (root == null || !Objects.equals(root.getDeleteFlag(), 0) || !Objects.equals(root.getRepairType(), 0)) {
                throw new ServiceException(CommonErrorCode.NOT_EXIST);
            }
        }
        if (!Objects.equals(root.getTenantId(), user.getTenantId()) || !Objects.equals(root.getOrgId(), user.getOrgId())
                || !Objects.equals(root.getCreateBy(), user.getUserId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return root;
    }

    /**
     * 不等待长页锁地保存停止屏障，调用方仅持领取短锁直到本事务提交。
     *
     * @param request 原根或子任务以及人工停止原因
     * @param user 原根任务创建人
     * @return 已请求停止，不能据此认为已经排空或关闭
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairReconcileRespVo requestStop(InventoryRepairReconcileReqVo request, SimpleUserInfo user) {
        log.info("开始请求停止库存补修领取，taskId={}，operatorId={}", request.getTaskId(), user.getUserId());
        InventoryRepairTask root = authorizedRoot(request.getTaskId(), user);
        if (!List.of(0, 1, 5).contains(root.getStatus())) {
            InventoryRepairReconcileRespVo terminal = reconcile(request, user, List.of());
            decorateStop(terminal, root, false);
            return terminal;
        }
        // 1. 只追加独立管理事件，不改原状态、摘要、计数和游标。
        if (stopAudit(root) == null) {
            if (!Objects.equals(root.getRequestDigest(), digestService.digest(JSON.parse(root.getScopePayload())))) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            InventoryRepairItem audit = new InventoryRepairItem();
            audit.setTaskId(root.getId());
            audit.setTenantId(root.getTenantId());
            audit.setOrgId(root.getOrgId());
            audit.setCreateBy(user.getUserId());
            audit.setUpdateBy(user.getUserId());
            audit.setCreateTime(LocalDateTime.now());
            audit.setUpdateTime(audit.getCreateTime());
            audit.setDeleteFlag(0);
            audit.setStep(Integer.MIN_VALUE);
            audit.setTargetId(0L);
            audit.setStatus(0);
            audit.setUpdatedRows(0);
            audit.setReasonCode("REPAIR_STOP_REQUESTED");
            audit.setBeforePayload(digestService.canonicalize(root));
            audit.setAfterPayload(digestService.canonicalize(Map.of("action", 3, "rootTaskId", root.getId(),
                    "operatorId", user.getUserId(), "reason", request.getReason(), "requestDigest", root.getRequestDigest())));
            audit.setEvidenceDigest(digestService.digest(JSON.parse(audit.getAfterPayload())));
            if (itemMapper.insert(audit) != 1) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
        // 2. 重复停止保留首次原因和审计，不产生第二个事件。
        InventoryRepairReconcileRespVo report = new InventoryRepairReconcileRespVo();
        report.setTaskId(request.getTaskId());
        report.setRootTaskId(root.getId());
        report.setIssues(new ArrayList<>());
        report.setCanClose(false);
        report.setClosed(false);
        report.setCanResumePrecheck(false);
        report.setResumedPrecheck(false);
        decorateStop(report, root, false);
        if (report.getIssues().isEmpty()) {
            report.setStopState(1);
        }
        log.info("库存补修停止领取请求已准备提交，rootTaskId={}，operatorId={}", root.getId(), user.getUserId());
        return report;
    }

    /**
     * 补充停止进度；远程未知只有核验后才允许关闭。
     *
     * @param report 当前管理报告
     * @param root 已授权原根
     * @param draining 是否尚未取得全页执行锁
     */
    void decorateStop(InventoryRepairReconcileRespVo report, InventoryRepairTask root, boolean draining) {
        InventoryRepairItem audit = stopAudit(root);
        report.setStopRequested(audit != null);
        if (audit != null) {
            report.setCanResumePrecheck(false);
            if (!validStop(root, audit)) {
                planner.issue(report, root.getId(), "REPAIR_RECONCILE_PAGE_AUDIT_MISMATCH");
            }
        }
        report.setStopState(Boolean.TRUE.equals(report.getClosed()) ? 4 : audit == null ? 0 : draining ? 2 : 3);
    }

    /**
     * 全部执行锁已取得后读取待接管原页，不依据心跳推断远程回滚。
     *
     * @param request 明确申请收尾的原任务
     * @param user 原根创建人
     * @return 审计一致且已停止领取的在途页；只允许查询原回执
     */
    List<InventoryRepairTask> stoppedPages(InventoryRepairReconcileReqVo request, SimpleUserInfo user) {
        InventoryRepairTask root = authorizedRoot(request.getTaskId(), user);
        InventoryRepairItem audit = stopAudit(root);
        if (audit == null || !validStop(root, audit)) {
            return List.of();
        }
        List<InventoryRepairTask> tasks = relatedTasks(root);
        InventoryRepairReconcileRespVo check = planner.inspect(root, tasks,
                reconcileMapper.selectAuditStats(tasks.stream().map(InventoryRepairTask::getId).toList()));
        if (check.getIssues().stream().anyMatch(issue -> !"REPAIR_RECONCILE_REMOTE_RESULT_UNPROVEN".equals(issue.getCode()))) {
            return List.of();
        }
        return tasks.stream().filter(task -> !Objects.equals(task.getRepairType(), 0)
                && List.of(1, 5).contains(task.getStatus())).toList();
    }

    private InventoryRepairItem stopAudit(InventoryRepairTask root) {
        return itemMapper.selectOne(new LambdaQueryWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getTaskId, root.getId()).eq(InventoryRepairItem::getDeleteFlag, 0)
                .eq(InventoryRepairItem::getStep, Integer.MIN_VALUE).eq(InventoryRepairItem::getTargetId, 0L));
    }

    private boolean validStop(InventoryRepairTask root, InventoryRepairItem audit) {
        try {
            InventoryRepairTask before = JSON.parseObject(audit.getBeforePayload(), InventoryRepairTask.class);
            JSONObject after = JSON.parseObject(audit.getAfterPayload());
            return Objects.equals(audit.getTenantId(), root.getTenantId()) && Objects.equals(audit.getOrgId(), root.getOrgId())
                    && Objects.equals(audit.getCreateBy(), root.getCreateBy()) && Objects.equals(audit.getStatus(), 0)
                    && Objects.equals(audit.getUpdatedRows(), 0) && "REPAIR_STOP_REQUESTED".equals(audit.getReasonCode())
                    && Objects.equals(before.getId(), root.getId()) && Objects.equals(before.getTenantId(), root.getTenantId())
                    && Objects.equals(before.getOrgId(), root.getOrgId()) && Objects.equals(before.getCreateBy(), root.getCreateBy())
                    && Objects.equals(before.getRequestDigest(), root.getRequestDigest())
                    && Objects.equals(after.getInteger("action"), 3) && Objects.equals(after.getLong("rootTaskId"), root.getId())
                    && Objects.equals(after.getLong("operatorId"), root.getCreateBy())
                    && Objects.equals(after.getString("requestDigest"), root.getRequestDigest())
                    && after.getString("reason") != null && !after.getString("reason").isBlank()
                    && Objects.equals(audit.getEvidenceDigest(), digestService.digest(after));
        } catch (RuntimeException exception) {
            log.warn("库存补修停止管理事件损坏，rootTaskId={}", root.getId(), exception);
            return false;
        }
    }

    private List<InventoryRepairTask> relatedTasks(InventoryRepairTask root) {
        if (!Objects.equals(root.getRepairType(), 0)) {
            return List.of(root);
        }
        // ponytail: 单轮最多2000条任务；超限拒绝，不截断收尾，不做内存分页。
        List<InventoryRepairTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getDeleteFlag, 0).and(query -> query.eq(InventoryRepairTask::getId, root.getId())
                        .or().likeRight(InventoryRepairTask::getRequestKey, "global-" + root.getId() + "-"))
                .orderByAsc(InventoryRepairTask::getId).last("LIMIT 2001"));
        if (tasks.size() > 2000) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return tasks;
    }

    private void saveClosureAudit(InventoryRepairTask root, List<InventoryRepairTask> tasks, InventoryRepairReconcileReqVo request,
                                  InventoryRepairReconcileRespVo report, Long operatorId, List<InventoryRepairPageClosure> seals) {
        InventoryRepairItem audit = new InventoryRepairItem();
        audit.setTenantId(root.getTenantId());
        audit.setOrgId(root.getOrgId());
        audit.setCreateBy(operatorId);
        audit.setUpdateBy(operatorId);
        audit.setCreateTime(LocalDateTime.now());
        audit.setUpdateTime(audit.getCreateTime());
        audit.setDeleteFlag(0);
        audit.setTaskId(root.getId());
        // 保留0目标作为管理事件，区别于正目标业务对象及负目标页摘要，唯一键保证不重复收尾。
        audit.setStep(0);
        audit.setTargetId(0L);
        audit.setStatus(0);
        audit.setReasonCode("REPAIR_OPERATOR_CLOSED");
        audit.setUpdatedRows(0);
        audit.setEvidenceDigest(report.getEvidenceDigest());
        audit.setBeforePayload(digestService.canonicalize(tasks));
        audit.setAfterPayload(digestService.canonicalize(Map.of("operatorId", operatorId, "reason", request.getReason(),
                "requestedTaskId", request.getTaskId(), "evidenceDigest", report.getEvidenceDigest(),
                "status", 4, "businessUpdatedRows", 0, "remotePageClosures", seals)));
        if (itemMapper.insert(audit) != 1) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }
}
