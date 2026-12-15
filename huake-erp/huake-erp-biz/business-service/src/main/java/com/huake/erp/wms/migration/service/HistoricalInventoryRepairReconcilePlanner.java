package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.model.InventoryRepairReconcileAudit;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairIssueRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 仅根据已提交任务账与页审计判断是否可人工收尾，不重算业务库存与成本。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairReconcilePlanner {
    private final MigrationDigestService digestService;
    private final HistoricalInventoryRepairClosureProofService closureProofService;
    private final HistoricalInventoryRepairCostFlowService costFlowService;

    /**
     * 校验任务身份、已提交页及主任务已汇总位置，真实业务阻塞允许原样保留。
     *
     * @param root   认证过的根任务
     * @param tasks  根任务及全部有界子任务，按ID排序
     * @param audits 按任务步骤聚合的原审计
     * @return 核对报告与稳定证据摘要
     */
    public InventoryRepairReconcileRespVo inspect(InventoryRepairTask root, List<InventoryRepairTask> tasks,
                                                  List<InventoryRepairReconcileAudit> audits) {
        if (Objects.equals(root.getRepairType(), 0)) {
            costFlowService.hydrate(root);
            costFlowService.validateCostRoot(root);
        }
        InventoryRepairReconcileRespVo report = new InventoryRepairReconcileRespVo();
        report.setRootTaskId(root.getId());
        report.setIssues(new ArrayList<>());
        report.setTasks(responses(tasks));
        report.setObjectCount(sum(audits, InventoryRepairReconcileAudit::getObjectCount));
        report.setPageCount(sum(audits, InventoryRepairReconcileAudit::getPageCount));
        report.setUpdatedRows(sum(audits, InventoryRepairReconcileAudit::getUpdatedRows));
        JSONArray stableTasks = JSON.parseArray(digestService.canonicalize(tasks));
        for (int index = 0; index < stableTasks.size(); index++) {
            JSONObject stable = stableTasks.getJSONObject(index);
            // 心跳刷新不改变已提交事实；审批摘要忽略刷新时间，提交CAS仍匹配本次完整心跳前像。
            stable.remove("heartbeatAt");
            stable.remove("updateTime");
        }
        report.setEvidenceDigest(digestService.digest(Map.of("tasks", stableTasks, "audits", audits)));
        Map<Long, List<InventoryRepairReconcileAudit>> groups = audits.stream()
                .collect(Collectors.groupingBy(InventoryRepairReconcileAudit::getTaskId));
        // 1. 每个子任务按持久化范围核对，不将预检状态6算作实际修复。
        for (InventoryRepairTask task : tasks) {
            try {
                inspectTask(task, groups.getOrDefault(task.getId(), List.of()), report);
            } catch (RuntimeException exception) {
                issue(report, task.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
                log.warn("库存补修收尾范围无法解析，taskId={}", task.getId(), exception);
            }
        }
        // 2. 主汇总只核对游标以前的范围；预取完成但未汇总的子任务不是计数损坏。
        if (Objects.equals(root.getRepairType(), 0)) {
            try {
                inspectMaster(root, tasks, report);
            } catch (RuntimeException exception) {
                issue(report, root.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
                log.warn("库存补修主子关系无法解析，taskId={}", root.getId(), exception);
            }
        }
        boolean active = tasks.stream().anyMatch(this::active);
        if (active && !active(root)) {
            issue(report, root.getId(), "REPAIR_RECONCILE_ALREADY_TERMINAL");
        }
        // 终态标记不等于收尾证明；取得管理事件后再显式核验，事实规划不访问数据库。
        report.setClosed(false);
        if (Objects.equals(root.getStatus(), 4) && "REPAIR_OPERATOR_CLOSED".equals(root.getErrorCode())) {
            issue(report, root.getId(), "REPAIR_RECONCILE_CLOSURE_PROOF_INVALID");
        }
        report.setCanClose(active && report.getIssues().isEmpty());
        if (!active && !report.getClosed()) {
            issue(report, root.getId(), "REPAIR_RECONCILE_ALREADY_TERMINAL");
        }
        return report;
    }

    /**
     * 按原证明设置可信关闭标志，任何事实核验问题均继续阻止可信关闭。
     *
     * @param report 事实核对报告
     * @param root 原根任务
     * @param tasks 完整任务快照
     * @param audits 完整业务审计聚合
     * @param proof 原管理事件
     */
    public void applyClosureProof(InventoryRepairReconcileRespVo report, InventoryRepairTask root,
                                  List<InventoryRepairTask> tasks, List<InventoryRepairReconcileAudit> audits,
                                  InventoryRepairItem proof) {
        if (!closureProofService.valid(root, tasks, audits, proof)) {
            return;
        }
        report.getIssues().removeIf(item -> List.of("REPAIR_RECONCILE_CLOSURE_PROOF_INVALID",
                "REPAIR_RECONCILE_ALREADY_TERMINAL").contains(item.getCode()));
        report.setClosed(report.getIssues().isEmpty());
        report.setCanClose(false);
        log.debug("库存补修关闭证明核验完成，rootTaskId={}，closed={}", root.getId(), report.getClosed());
    }

    private void inspectTask(InventoryRepairTask task, List<InventoryRepairReconcileAudit> audits,
                             InventoryRepairReconcileRespVo report) {
        if (task.getStatus() == null || task.getStatus() < 0 || task.getStatus() > 5
                || task.getMode() == null || task.getMode() < 0 || task.getMode() > 1
                || task.getRepairType() == null || task.getRepairType() < 0 || task.getRepairType() > 8
                || !Objects.equals(task.getRequestDigest(), digestService.digest(JSON.parse(task.getScopePayload())))
                || active(task) && task.getFinishedAt() != null) {
            issue(report, task.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
            return;
        }
        if (task.getRepairType() == 0) {
            if (audits.stream().anyMatch(row -> row.getObjectCount() != 0 || row.getPageCount() != 0 || row.getInvalidCount() != 0)) {
                issue(report, task.getId(), "REPAIR_RECONCILE_PAGE_AUDIT_MISMATCH");
            }
            return;
        }
        InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
        List<Integer> steps = scope.getSteps();
        if (steps == null || steps.isEmpty() || task.getCurrentStep() == null || task.getCurrentStep() < 0
                || task.getCurrentStep() > steps.size() || !Objects.equals(task.getOrgId(), scope.getOrgId())
                || List.of(2, 3).contains(task.getStatus()) && task.getCurrentStep() != steps.size()
                || !Objects.equals(task.getRepairType(), scope.getRepairType()) || !Objects.equals(task.getMode(), scope.getMode())
                || !Objects.equals(task.getRequestKey(), scope.getRequestKey())
                || !Objects.equals(task.getPrecheckTaskId(), scope.getPrecheckTaskId())) {
            issue(report, task.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
            return;
        }
        if (active(task) && task.getStatus() != 0 && !List.of(1, 2, 6, 7).contains(task.getRepairType())
                && !(Objects.equals(task.getRepairType(), 3) && Objects.equals(task.getMode(), 0))) {
            // ERP槽位锁只能排除ERP执行。远程超时后WMS仍可能在提交，禁止以空审计认定未执行。
            issue(report, task.getId(), "REPAIR_RECONCILE_REMOTE_RESULT_UNPROVEN");
        }
        // 类型3预检在WMS强制使用空业务写集合，允许人工终止等待；迟到预检仅保留原WMS审计，
        // 不接收进已关闭ERP任务，也不将原预检视为成功。执行页未知结果仍按上方规则阻塞。
        if (sum(audits, InventoryRepairReconcileAudit::getObjectCount) != task.getScannedCount()
                || sum(audits, InventoryRepairReconcileAudit::getRepairedCount) != task.getRepairedCount()
                || sum(audits, InventoryRepairReconcileAudit::getSkippedCount) != task.getSkippedCount()
                || sum(audits, InventoryRepairReconcileAudit::getBlockedCount) != task.getBlockedCount()) {
            issue(report, task.getId(), "REPAIR_RECONCILE_AUDIT_COUNTS_MISMATCH");
        }
        for (InventoryRepairReconcileAudit audit : audits) {
            if (audit.getInvalidCount() != 0 || audit.getStep() == null
                    || audit.getStep() != 0 && !steps.contains(audit.getStep())
                    || audit.getStep() != 0 && steps.indexOf(audit.getStep()) > task.getCurrentStep()
                    || audit.getStep() == 0 && audit.getObjectCount() + audit.getPageCount() != 0
                    || audit.getObjectCount() != audit.getSummaryObjectCount()
                    || audit.getBlockedCount() - audit.getFailedCount() != audit.getSummaryBlockedCount()
                    || audit.getFailedCount() != audit.getSummaryFailedCount()) {
                issue(report, task.getId(), "REPAIR_RECONCILE_PAGE_AUDIT_MISMATCH");
            }
        }
        if (task.getCurrentStep() < steps.size()) {
            int step = steps.get(task.getCurrentStep());
            long max = audits.stream().filter(row -> Objects.equals(row.getStep(), step))
                    .mapToLong(InventoryRepairReconcileAudit::getMaxTargetId).max().orElse(0);
            if (task.getCursorId() == null || task.getCursorId() != max) {
                issue(report, task.getId(), "REPAIR_RECONCILE_CURSOR_MISMATCH");
            }
        } else if (!Objects.equals(task.getCursorId(), 0L) || active(task)) {
            issue(report, task.getId(), "REPAIR_RECONCILE_CURSOR_MISMATCH");
        }
    }

    private void inspectMaster(InventoryRepairTask root, List<InventoryRepairTask> tasks,
                               InventoryRepairReconcileRespVo report) {
        List<InventoryRepairScope> scopes = JSON.parseArray(root.getScopePayload(), InventoryRepairScope.class);
        int stage = root.getCurrentStep();
        long cursor = root.getCursorId();
        int stages = HistoricalInventoryRepairGlobalService.types(root).size();
        if (scopes == null || scopes.size() > 1000 || !Objects.equals(root.getMode(), 1)
                || stage < 0 || stage > stages || cursor < 0
                || stage == stages && cursor != 0 || stage < stages && cursor >= Math.max(1, scopes.size())) {
            issue(report, root.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
            return;
        }
        long[] expected = new long[4];
        Map<String, InventoryRepairTask> children = tasks.stream().filter(t -> !t.getId().equals(root.getId()))
                .collect(Collectors.toMap(InventoryRepairTask::getRequestKey, t -> t));
        for (InventoryRepairTask child : children.values()) {
            String[] key = child.getRequestKey().split("-");
            int childStage = Integer.parseInt(key[2]);
            int index = Integer.parseInt(key[3]);
            int mode = Integer.parseInt(key[4]);
            if (key.length != 5 || !key[0].equals("global") || !key[1].equals(root.getId().toString())
                    || childStage < 0 || childStage >= stages || childStage > stage || index < 0 || index >= scopes.size()
                    || !Objects.equals(child.getTenantId(), scopes.get(index).getTenantId())
                    || !Objects.equals(child.getOrgId(), scopes.get(index).getOrgId())
                    || !Objects.equals(child.getCreateBy(), root.getCreateBy()) || !Objects.equals(child.getMode(), mode)
                    || !Objects.equals(child.getRepairType(), HistoricalInventoryRepairGlobalService.types(root).get(childStage))
                    || !List.of(HistoricalInventoryRepairGlobalService.steps(root).get(childStage)).equals(
                    JSON.parseObject(child.getScopePayload(), InventoryRepairSubmitReqVo.class).getSteps())) {
                issue(report, child.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
            }
            if (mode == 1) {
                InventoryRepairTask preview = children.get("global-" + root.getId() + "-" + childStage + "-" + index + "-0");
                if (preview == null || !Objects.equals(preview.getId(), child.getPrecheckTaskId())) {
                    issue(report, child.getId(), "REPAIR_RECONCILE_SCOPE_INVALID");
                }
            }
        }
        // 只重演计数归集，不创建任何缺失任务、不执行业务、不推进原游标。
        for (int previousStage = 0; previousStage <= Math.min(stage, stages - 1); previousStage++) {
            int end = previousStage < stage ? scopes.size() : Math.toIntExact(cursor);
            for (int index = 0; index < end; index++) {
                String prefix = "global-" + root.getId() + "-" + previousStage + "-" + index + "-";
                account(children.get(prefix + "0"), children.get(prefix + "1"), expected, report, root.getId());
            }
        }
        if (expected[0] != root.getScannedCount() || expected[1] != root.getRepairedCount()
                || expected[2] != root.getSkippedCount() || expected[3] != root.getBlockedCount()) {
            issue(report, root.getId(), "REPAIR_RECONCILE_MASTER_COUNTS_MISMATCH");
        }
    }

    private void account(InventoryRepairTask preview, InventoryRepairTask execution, long[] expected,
                         InventoryRepairReconcileRespVo report, Long masterId) {
        if (preview == null || active(preview)) {
            issue(report, masterId, "REPAIR_RECONCILE_MASTER_COUNTS_MISMATCH");
        } else if (preview.getStatus() == 4) {
            expected[3]++;
        } else if (preview.getStatus() == 2 && preview.getScannedCount() == 0 && preview.getBlockedCount() == 0) {
            return;
        } else if (execution == null || active(execution)) {
            issue(report, masterId, "REPAIR_RECONCILE_MASTER_COUNTS_MISMATCH");
        } else {
            expected[0] += execution.getScannedCount();
            expected[1] += execution.getRepairedCount();
            expected[2] += execution.getSkippedCount();
            expected[3] += execution.getBlockedCount();
            if (execution.getStatus() == 4 && execution.getBlockedCount() == 0) {
                expected[3]++;
            }
        }
    }

    /**
     * 批量转换公开任务状态，不暴露原始范围载荷。
     *
     * @param tasks 已授权任务快照
     * @return 精确原状态及计数
     */
    public List<InventoryRepairTaskRespVo> responses(List<InventoryRepairTask> tasks) {
        return tasks.stream().map(task -> {
            InventoryRepairTaskRespVo response = new InventoryRepairTaskRespVo();
            BeanUtils.copyProperties(task, response);
            response.setFinished(task.getStatus() != null && task.getStatus() >= 2 && task.getStatus() <= 4);
            return response;
        }).toList();
    }

    /**
     * 仅为显式选中的待核对拣货预检页开放恢复，不放宽任何执行页的未知结果保护。
     *
     * @param report     已完成主子关系、审计、游标与外部依赖核对的报告
     * @param tasks      原范围完整任务快照
     * @param selectedId 明确指定的原子任务ID，不支持主任务批量恢复
     */
    public void inspectPrecheckResume(InventoryRepairReconcileRespVo report, List<InventoryRepairTask> tasks, Long selectedId) {
        List<Long> candidates = tasks.stream().filter(task -> Objects.equals(task.getRepairType(), 3)
                        && Objects.equals(task.getMode(), 0) && Objects.equals(task.getStatus(), 5))
                .map(InventoryRepairTask::getId).toList();
        // 仅豁免经逐项证明为只读拣货预检的远程未知；其它模式、损坏审计或外部依赖均继续阻止恢复。
        report.setCanResumePrecheck(candidates.contains(selectedId) && report.getIssues().stream()
                .allMatch(issue -> "REPAIR_RECONCILE_REMOTE_RESULT_UNPROVEN".equals(issue.getCode())
                        && candidates.contains(issue.getSourceId())));
        report.setResumedPrecheck(false);
    }

    /**
     * 合并相同任务原因，避免一项页级问题重复输出。
     *
     * @param report 当前报告
     * @param taskId 直接证据任务ID
     * @param code   国际化原因码
     */
    public void issue(InventoryRepairReconcileRespVo report, Long taskId, String code) {
        if (report.getIssues().stream().anyMatch(row -> Objects.equals(row.getSourceId(), taskId) && code.equals(row.getCode()))) {
            return;
        }
        InventoryRepairIssueRespVo issue = new InventoryRepairIssueRespVo();
        issue.setSourceId(taskId);
        issue.setCode(code);
        report.getIssues().add(issue);
        report.setClosed(false);
        report.setCanClose(false);
    }

    private long sum(List<InventoryRepairReconcileAudit> rows, ToLongFunction<InventoryRepairReconcileAudit> field) {
        return rows.stream().mapToLong(field).sum();
    }

    private boolean active(InventoryRepairTask task) {
        return task.getStatus() != null && List.of(0, 1, 5).contains(task.getStatus());
    }
}
