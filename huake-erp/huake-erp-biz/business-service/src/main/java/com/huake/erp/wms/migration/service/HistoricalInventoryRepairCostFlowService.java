package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.dao.InventoryRepairCostFlowMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 原库存根成本职责移交与独立成本根的持久准入证明，不改原范围或历史阶段身份。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairCostFlowService {
    static final long HANDOFF_TARGET = -2L;
    static final String HANDOFF_REASON = "REPAIR_COST_STAGES_HANDED_OFF";
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final InventoryRepairCostFlowMapper flowMapper;
    private final MigrationDigestService digestService;
    private final HistoricalInventoryRepairClosureProofService closureProofService;
    @Resource
    @Lazy
    private HistoricalInventoryRepairReconcilePersistService reconcilePersistService;

    /**
     * 仅在真实审计、原根不可变身份和未执行后继均闭合时启用显式阶段移交。
     *
     * @param root 数据库读取的原根
     */
    public void hydrate(InventoryRepairTask root) {
        root.setCostHandoffValidated(false);
        InventoryRepairItem proof = proof(root.getId());
        if (proof == null) {
            return;
        }
        validateProof(root, proof);
        root.setCostHandoffValidated(true);
    }

    /**
     * 必须在GLOBAL与ADMISSION锁内调用；本地事务只追加管理证书，原任务字段不变。
     *
     * @param sourceRootId 原库存根
     * @param reason 原创建人的显式移交理由
     * @param user 当前已认证操作者
     * @return 原库存根及已验证的成本移交标志
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairTask handoff(Long sourceRootId, String reason, SimpleUserInfo user) {
        // 1. 认证原根，不以SQL改过的scope、状态或孤立marker替代移交证据。
        InventoryRepairTask root = authorized(sourceRootId, user);
        hydrate(root);
        if (root.isCostHandoffValidated()) {
            log.info("复用原库存成本移交证书，rootTaskId={}", root.getId());
            return root;
        }
        List<InventoryRepairScope> scopes = scopes(root);
        if (isCost(root) || inventoryOnly(root) || root.getCurrentStep() == null || root.getCurrentStep() < 0
                || root.getCurrentStep() > 9 || root.getCurrentStep() == 9 && root.getCursorId() != 0
                || !List.of(0, 1, 5).contains(root.getStatus())
                || root.getFinishedAt() != null || taskMapper.hasStopRequest(root.getId())
                || reason == null || reason.isBlank() || reason.length() > 500 || scopes.isEmpty()) {
            reject();
        }
        requireUnstarted(root);
        // 2. 原首九阶段、游标、范围摘要和计数保留；只追加独立管理空间的永久授权。
        InventoryRepairItem audit = new InventoryRepairItem();
        audit.setTaskId(root.getId());
        audit.setTenantId(root.getTenantId());
        audit.setOrgId(root.getOrgId());
        audit.setCreateBy(user.getUserId());
        audit.setUpdateBy(user.getUserId());
        audit.setCreateTime(LocalDateTime.now());
        audit.setUpdateTime(audit.getCreateTime());
        audit.setDeleteFlag(0);
        audit.setStep(0);
        audit.setTargetId(HANDOFF_TARGET);
        audit.setStatus(0);
        audit.setUpdatedRows(0);
        audit.setReasonCode(HANDOFF_REASON);
        audit.setBeforePayload(digestService.canonicalize(root));
        audit.setAfterPayload(digestService.canonicalize(Map.of("version", 1, "sourceRootId", root.getId(),
                "operatorId", user.getUserId(), "reason", reason, "sourceRequestDigest", root.getRequestDigest(),
                "originalTypes", HistoricalInventoryRepairGlobalService.types(root),
                "originalSteps", HistoricalInventoryRepairGlobalService.steps(root),
                "retainedStages", 9, "costTypes", List.of(6, 6, 7), "costSteps", List.of(2, 1, 1))));
        audit.setEvidenceDigest(proofDigest(audit));
        itemMapper.insert(audit);
        hydrate(root);
        log.info("库存未执行成本阶段已授权移交，rootTaskId={}，auditId={}", root.getId(), audit.getId());
        return root;
    }

    /**
     * 在GLOBAL、ADMISSION锁内提交成本轮；正常完成或正规关闭核账通过才建后继。
     *
     * @param sourceRootId 原库存根
     * @param user 原根创建人
     * @return 新建或原样复用的成本根
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairTask submitCost(Long sourceRootId, SimpleUserInfo user) {
        // 1. 读取原始固化范围和授权证明；已执行的旧成本后继不能迁移到新任务。
        InventoryRepairTask source = authorized(sourceRootId, user);
        hydrate(source);
        if (isCost(source) || !inventoryOnly(source) && !source.isCostHandoffValidated()
                || !List.of(2, 3).contains(source.getStatus()) || source.getCurrentStep() != 9
                || source.getCursorId() != 0 || source.getFinishedAt() == null || taskMapper.hasStopRequest(source.getId())) {
            reject();
        }
        requireUnstarted(source);
        // 已确认失败(status=4)的页已是终态且不再变化，不作为未完成阻断；真正失败的业务对象仍由下面的failures校验拦截。
        long unfinished = taskMapper.selectCount(new LambdaQueryWrapper<InventoryRepairTask>()
                .likeRight(InventoryRepairTask::getRequestKey, "global-" + source.getId() + "-")
                .and(q -> q.ne(InventoryRepairTask::getDeleteFlag, 0).or().notIn(InventoryRepairTask::getStatus, 2, 3, 4)));
        String children = "SELECT id FROM wms_inventory_repair_task WHERE request_key LIKE 'global-" + source.getId() + "-%'";
        long failures = itemMapper.selectCount(new LambdaQueryWrapper<InventoryRepairItem>()
                .inSql(InventoryRepairItem::getTaskId, children).gt(InventoryRepairItem::getTargetId, 0)
                .eq(InventoryRepairItem::getStatus, 4));
        if (unfinished != 0 || failures != 0) {
            reject();
        }
        String key = "cost-run-" + source.getId() + "-v1";
        InventoryRepairTask existing = latestCost(source, null);
        if (existing != null) {
            validateCostBinding(existing, source);
            if (!List.of(2, 3).contains(existing.getStatus()) && !operatorClosed(existing)) {
                log.info("独立成本轮尚未正常完成，保留原任务与原回执，sourceRootId={}，costRootId={}", sourceRootId, existing.getId());
                return existing;
            }
            if (!operatorClosed(existing)) {
                requireCompletedCost(existing);
            }
            requireCostReconciled(existing, user);
            key += "-r" + existing.getId();
        }
        if (taskMapper.selectCount(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .in(InventoryRepairTask::getStatus, 0, 1, 5)) != 0) {
            // 其他库存根可能继续改变成本依据；不允许新成本任务与之交叉启动。
            reject();
        }
        // 真正创建新轮前沿用库存准入门禁；完整旧轮业务阻塞不等于未知或失败页。
        closureProofService.requirePriorClosures();
        // 2. 新根固化流程与原范围绑定；不重新发现组织，不复制任何库存业务页。
        List<InventoryRepairScope> scopes = scopes(source);
        String handoffDigest = source.isCostHandoffValidated() ? proof(source.getId()).getEvidenceDigest() : source.getRequestDigest();
        scopes.forEach(scope -> {
            scope.setCostOnlyVersion(1);
            scope.setInventoryOnlyVersion(null);
            scope.setCostValuationVersion(1);
            scope.setSourceRootId(source.getId());
            scope.setSourceScopeDigest(source.getRequestDigest());
            scope.setSourceHandoffDigest(handoffDigest);
        });
        InventoryRepairTask cost = new InventoryRepairTask();
        cost.setTenantId(source.getTenantId());
        cost.setOrgId(source.getOrgId());
        cost.setCreateBy(user.getUserId());
        cost.setUpdateBy(user.getUserId());
        cost.setCreateTime(LocalDateTime.now());
        cost.setUpdateTime(cost.getCreateTime());
        cost.setDeleteFlag(0);
        cost.setRepairType(0);
        cost.setMode(1);
        cost.setRequestKey(key);
        cost.setScopePayload(digestService.canonicalize(scopes));
        cost.setRequestDigest(digestService.digestPayload(cost.getScopePayload()));
        cost.setStatus(0);
        cost.setCurrentStep(0);
        cost.setCursorId(0L);
        cost.setScannedCount(0L);
        cost.setRepairedCount(0L);
        cost.setSkippedCount(0L);
        cost.setBlockedCount(0L);
        taskMapper.insert(cost);
        validateCostBinding(cost, source);
        log.info("独立成本轮已入队，sourceRootId={}，costRootId={}，previousCostRootId={}，scopes={}",
                sourceRootId, cost.getId(), existing == null ? null : existing.getId(), scopes.size());
        return cost;
    }

    /**
     * 成本根每次推进均重新验证原库存根与移交证明，不能把手改scope或孤立任务当成授权。
     *
     * @param cost 独立成本根
     */
    public void validateCostRoot(InventoryRepairTask cost) {
        if (!isCost(cost)) {
            return;
        }
        List<InventoryRepairScope> scopes = scopes(cost);
        InventoryRepairTask source = taskMapper.selectById(scopes.get(0).getSourceRootId());
        if (source == null) {
            reject();
        }
        hydrate(source);
        validateCostBinding(cost, source);
    }

    /**
     * 旧根未显式移交时不能首次派发成本尾；已有任何成本子任务的历史根保留原后继语义。
     *
     * @param root 已校验移交证书的根
     */
    public void requireTailAdmission(InventoryRepairTask root) {
        if (!isCost(root) && !inventoryOnly(root) && !root.isCostHandoffValidated()
                && root.getCurrentStep() >= 9 && flowMapper.tailTasks(root.getId()) == 0) {
            throw new IllegalStateException("REPAIR_COST_HANDOFF_REQUIRED");
        }
    }

    /**
     * 最近轮不按删除、状态或租户过滤，异常同源记录必须被校验，不能被隐藏后另开一轮。
     */
    private InventoryRepairTask latestCost(InventoryRepairTask source, Long beforeId) {
        return taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .likeRight(InventoryRepairTask::getRequestKey, "cost-run-" + source.getId() + "-")
                .lt(JHLongUtil.isNotNullOrZero(beforeId), InventoryRepairTask::getId, beforeId)
                .orderByDesc(InventoryRepairTask::getId).last("LIMIT 1"));
    }

    /**
     * 核对与新建处于同一本地事务；正规关闭必须验原关闭证明，未知意图与缺账仍拒绝。
     */
    private void requireCostReconciled(InventoryRepairTask cost, SimpleUserInfo user) {
        InventoryRepairReconcileReqVo request = new InventoryRepairReconcileReqVo();
        request.setTaskId(cost.getId());
        request.setAction(0);
        InventoryRepairReconcileRespVo report = reconcilePersistService.reconcile(request, user);
        if (report == null || !Objects.equals(report.getTaskId(), cost.getId())
                || !Objects.equals(report.getRootTaskId(), cost.getId()) || report.getEvidenceDigest() == null
                || !report.getEvidenceDigest().matches("[a-f0-9]{64}") || report.getIssues() == null
                || report.getTasks() == null || report.getTasks().isEmpty()) {
            reject();
        }
        if (operatorClosed(cost)) {
            // 原停止屏障保留；closed=true只来自真实关闭证明及完整账核验，不能凭错误码放行。
            if (!Boolean.TRUE.equals(report.getClosed()) || !report.getIssues().isEmpty()
                    || report.getTasks().stream().anyMatch(task -> !List.of(2, 3, 4).contains(task.getStatus())
                    || task.getFinishedAt() == null)) {
                reject();
            }
        } else if (!Boolean.FALSE.equals(report.getStopRequested()) || Boolean.TRUE.equals(report.getClosed())
                || report.getIssues().stream().anyMatch(issue -> !"REPAIR_RECONCILE_ALREADY_TERMINAL".equals(issue.getCode())
                || !Objects.equals(issue.getSourceId(), cost.getId()))
                || report.getTasks().stream().anyMatch(task -> !List.of(2, 3).contains(task.getStatus())
                || task.getFinishedAt() == null || !Objects.equals(task.getCursorId(), 0L))) {
            reject();
        }
    }

    /**
     * 仅识别进入关闭证明核验的原标记；该标记本身不是新轮准入凭证。
     */
    private boolean operatorClosed(InventoryRepairTask cost) {
        return Objects.equals(cost.getStatus(), 4) && "REPAIR_OPERATOR_CLOSED".equals(cost.getErrorCode());
    }

    /**
     * 只接受自然完成全部三个成本阶段的原轮，不把人工收尾或停止屏障当成重跑授权。
     */
    private void requireCompletedCost(InventoryRepairTask cost) {
        if (!List.of(2, 3).contains(cost.getStatus()) || !Objects.equals(cost.getCurrentStep(), 3)
                || !Objects.equals(cost.getCursorId(), 0L) || cost.getFinishedAt() == null || cost.getErrorCode() != null
                || taskMapper.hasStopRequest(cost.getId())) {
            reject();
        }
    }

    /**
     * 每次推进都按真实紧邻前轮验证稳定键和完整范围；不能只信调用方拼出的后缀ID。
     */
    private void validateCostBinding(InventoryRepairTask cost, InventoryRepairTask source) {
        validateCostContents(cost, source);
        InventoryRepairTask previous = latestCost(source, cost.getId());
        String expectedKey = "cost-run-" + source.getId() + "-v1";
        if (previous != null) {
            // 只校验前驱事实，不再次调用整账核对，避免核对Planner回调本服务时递归。
            validateCostContents(previous, source);
            if (operatorClosed(previous)) {
                if (!reconcilePersistService.closedCostPredecessor(previous)) {
                    reject();
                }
            } else {
                requireCompletedCost(previous);
            }
            InventoryRepairTask prior = latestCost(source, previous.getId());
            String previousKey = prior == null ? expectedKey : expectedKey + "-r" + prior.getId();
            if (!Objects.equals(previous.getRequestKey(), previousKey)) {
                reject();
            }
            expectedKey += "-r" + previous.getId();
        }
        if (!Objects.equals(cost.getRequestKey(), expectedKey)) {
            reject();
        }
    }

    /**
     * 验证原来源授权和成本轮不可变内容，保留原组织顺序及移交摘要。
     */
    private void validateCostContents(InventoryRepairTask cost, InventoryRepairTask source) {
        List<InventoryRepairScope> actual = scopes(cost);
        List<InventoryRepairScope> expected = scopes(source);
        String handoff = source.isCostHandoffValidated() ? proof(source.getId()).getEvidenceDigest() : source.getRequestDigest();
        if (!JHLongUtil.isNotNullOrZero(cost.getId()) || !Objects.equals(cost.getDeleteFlag(), 0)
                || !Objects.equals(cost.getRepairType(), 0) || !Objects.equals(cost.getMode(), 1) || !isCost(cost)
                || !Objects.equals(source.getDeleteFlag(), 0) || !Objects.equals(source.getRepairType(), 0)
                || !Objects.equals(source.getMode(), 1)
                || !Objects.equals(cost.getCreateBy(), source.getCreateBy())
                || !Objects.equals(cost.getTenantId(), source.getTenantId()) || !Objects.equals(cost.getOrgId(), source.getOrgId())
                || !cost.getRequestKey().matches("cost-run-" + source.getId() + "-v1(?:-r[1-9][0-9]{0,18})?")
                || !List.of(2, 3).contains(source.getStatus()) || source.getCurrentStep() != 9 || source.getCursorId() != 0
                || source.getFinishedAt() == null || !inventoryOnly(source) && !source.isCostHandoffValidated()
                || actual.size() != expected.size()) {
            reject();
        }
        for (int index = 0; index < actual.size(); index++) {
            InventoryRepairScope a = actual.get(index);
            InventoryRepairScope e = expected.get(index);
            if (!Objects.equals(a.getTenantId(), e.getTenantId()) || !Objects.equals(a.getOrgId(), e.getOrgId())
                    || !Objects.equals(a.getSourceRootId(), source.getId()) || !Objects.equals(a.getCostOnlyVersion(), 1)
                    || !Objects.equals(a.getCostValuationVersion(), 1) || a.getInventoryOnlyVersion() != null
                    || !Objects.equals(a.getSourceScopeDigest(), source.getRequestDigest())
                    || !Objects.equals(a.getSourceHandoffDigest(), handoff)) {
                reject();
            }
        }
    }

    private void validateProof(InventoryRepairTask root, InventoryRepairItem audit) {
        if (!Objects.equals(audit.getTaskId(), root.getId()) || !Objects.equals(audit.getTenantId(), root.getTenantId())
                || !Objects.equals(audit.getOrgId(), root.getOrgId()) || !Objects.equals(audit.getCreateBy(), root.getCreateBy())
                || !Objects.equals(audit.getDeleteFlag(), 0) || !Objects.equals(audit.getStep(), 0)
                || !Objects.equals(audit.getTargetId(), HANDOFF_TARGET) || !Objects.equals(audit.getStatus(), 0)
                || !Objects.equals(audit.getUpdatedRows(), 0) || !HANDOFF_REASON.equals(audit.getReasonCode())
                || !Objects.equals(audit.getEvidenceDigest(), proofDigest(audit))) {
            reject();
        }
        InventoryRepairTask before = JSON.parseObject(audit.getBeforePayload(), InventoryRepairTask.class);
        JSONObject after = JSON.parseObject(audit.getAfterPayload());
        scopes(root);
        if (isCost(root) || inventoryOnly(root) || !Objects.equals(root.getDeleteFlag(), 0)
                || !Objects.equals(root.getRepairType(), 0) || !Objects.equals(root.getMode(), 1)
                || !Objects.equals(before.getDeleteFlag(), root.getDeleteFlag())
                || !Objects.equals(before.getRepairType(), root.getRepairType()) || !Objects.equals(before.getMode(), root.getMode())
                || !Objects.equals(before.getId(), root.getId())
                || !Objects.equals(before.getTenantId(), root.getTenantId()) || !Objects.equals(before.getOrgId(), root.getOrgId())
                || !Objects.equals(before.getCreateBy(), root.getCreateBy()) || !Objects.equals(before.getRequestKey(), root.getRequestKey())
                || !Objects.equals(before.getRequestDigest(), root.getRequestDigest())
                || !Objects.equals(JSON.parse(before.getScopePayload()), JSON.parse(root.getScopePayload()))
                || before.getCurrentStep() < 0 || before.getCurrentStep() > 9
                || before.getCurrentStep() == 9 && before.getCursorId() != 0 || before.getCurrentStep() > root.getCurrentStep()
                || root.getCurrentStep() > 9 || before.getCursorId() < 0 || root.getCursorId() < 0
                || Objects.equals(before.getCurrentStep(), root.getCurrentStep()) && root.getCursorId() < before.getCursorId()
                || !List.of(0, 1, 5).contains(before.getStatus()) || before.getFinishedAt() != null
                || root.getScannedCount() < before.getScannedCount() || root.getRepairedCount() < before.getRepairedCount()
                || root.getSkippedCount() < before.getSkippedCount() || root.getBlockedCount() < before.getBlockedCount()
                || !Objects.equals(after.getInteger("version"), 1) || !Objects.equals(after.getLong("sourceRootId"), root.getId())
                || !Objects.equals(after.getLong("operatorId"), root.getCreateBy()) || after.getString("reason") == null
                || after.getString("reason").isBlank() || !Objects.equals(after.getString("sourceRequestDigest"), root.getRequestDigest())
                || !Objects.equals(after.getList("originalTypes", Integer.class), HistoricalInventoryRepairGlobalService.types(before))
                || !Objects.equals(after.getList("originalSteps", Integer.class), HistoricalInventoryRepairGlobalService.steps(before))
                || !Objects.equals(after.getInteger("retainedStages"), 9)
                || !List.of(6, 6, 7).equals(after.getList("costTypes", Integer.class))
                || !List.of(2, 1, 1).equals(after.getList("costSteps", Integer.class))) {
            reject();
        }
        requireUnstarted(root);
    }

    private void requireUnstarted(InventoryRepairTask root) {
        if (flowMapper.tailTasks(root.getId()) != 0 || flowMapper.intents(root.getId()) != 0) {
            reject();
        }
    }

    private InventoryRepairItem proof(Long rootId) {
        return itemMapper.selectOne(new LambdaQueryWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getTaskId, rootId).eq(InventoryRepairItem::getStep, 0)
                .eq(InventoryRepairItem::getTargetId, HANDOFF_TARGET));
    }

    private String proofDigest(InventoryRepairItem audit) {
        return digestService.digest(Map.of("before", JSON.parse(audit.getBeforePayload()), "after", JSON.parse(audit.getAfterPayload())));
    }

    InventoryRepairTask authorized(Long rootId, SimpleUserInfo user) {
        InventoryRepairTask root = taskMapper.selectById(rootId);
        if (root == null || !Objects.equals(root.getDeleteFlag(), 0) || !Objects.equals(root.getRepairType(), 0)
                || !Objects.equals(root.getMode(), 1) || !Objects.equals(root.getTenantId(), user.getTenantId())
                || !Objects.equals(root.getOrgId(), user.getOrgId()) || !Objects.equals(root.getCreateBy(), user.getUserId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        scopes(root);
        return root;
    }

    private List<InventoryRepairScope> scopes(InventoryRepairTask root) {
        if (!Objects.equals(root.getRequestDigest(), digestService.digest(JSON.parse(root.getScopePayload())))) {
            reject();
        }
        List<InventoryRepairScope> scopes = JSON.parseArray(root.getScopePayload(), InventoryRepairScope.class);
        if (scopes == null || scopes.isEmpty() || scopes.size() > 10000) {
            reject();
        }
        return scopes;
    }

    static boolean isCost(InventoryRepairTask root) {
        return root.getRequestKey() != null && root.getRequestKey().startsWith("cost-run-");
    }

    static boolean inventoryOnly(InventoryRepairTask root) {
        List<InventoryRepairScope> scopes = JSON.parseArray(root.getScopePayload(), InventoryRepairScope.class);
        return scopes != null && !scopes.isEmpty() && scopes.stream().allMatch(s -> Objects.equals(s.getInventoryOnlyVersion(), 1));
    }

    private void reject() {
        throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
    }
}
