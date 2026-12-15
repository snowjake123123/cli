package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.migration.dao.InventoryRepairReconcileMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairReconcileAudit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 核验人工关闭的持久化证明，阻止异常终态绕过新轮准入。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairClosureProofService {
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairReconcileMapper reconcileMapper;
    private final MigrationDigestService digestService;

    /**
     * 纯内存核验原管理证明与当前任务、审计，不读取数据库或推测被覆盖的历史状态。
     *
     * @param root 原根任务
     * @param tasks 完整有界任务集合
     * @param audits 业务审计聚合，不含合法管理事件
     * @param proof 根任务唯一的关闭管理事件
     * @return 是否具备有效关闭证明
     */
    public boolean valid(InventoryRepairTask root, List<InventoryRepairTask> tasks,
                         List<InventoryRepairReconcileAudit> audits, InventoryRepairItem proof) {
        try {
            // 1. 关闭标记和管理事件必须属于原根身份，且全部任务已停止。
            if (!closed(root) || tasks.isEmpty() || tasks.stream().anyMatch(this::active)
                    || tasks.stream().noneMatch(t -> Objects.equals(t.getId(), root.getId()))
                    || proof == null || !Objects.equals(proof.getTaskId(), root.getId())
                    || !Objects.equals(proof.getTenantId(), root.getTenantId())
                    || !Objects.equals(proof.getOrgId(), root.getOrgId())
                    || !Objects.equals(proof.getCreateBy(), root.getCreateBy())
                    || !Objects.equals(proof.getDeleteFlag(), 0) || !Objects.equals(proof.getStep(), 0)
                    || !Objects.equals(proof.getTargetId(), 0L) || !Objects.equals(proof.getStatus(), 0)
                    || !Objects.equals(proof.getUpdatedRows(), 0) || !"REPAIR_OPERATOR_CLOSED".equals(proof.getReasonCode())
                    || proof.getEvidenceDigest() == null || !proof.getEvidenceDigest().matches("[a-f0-9]{64}")
                    || audits.stream().anyMatch(audit -> audit.getInvalidCount() != 0)) {
                return false;
            }
            JSONObject after = JSON.parseObject(proof.getAfterPayload());
            if (after == null || !Objects.equals(after.getLong("operatorId"), root.getCreateBy())
                    || after.getString("reason") == null || after.getString("reason").isBlank()
                    || !Objects.equals(after.getString("evidenceDigest"), proof.getEvidenceDigest())
                    || !Objects.equals(after.getInteger("status"), 4)
                    || !Objects.equals(after.getInteger("businessUpdatedRows"), 0)) {
                return false;
            }
            List<InventoryRepairTask> before = JSON.parseArray(proof.getBeforePayload(), InventoryRepairTask.class);
            if (before == null || before.size() != tasks.size()) {
                return false;
            }
            // 2. 只接受已实现的原活动任务收尾协议，原终态必须逐字段保留。
            return !after.containsKey("version") && !after.containsKey("terminalReconciled")
                    && legacyTransition(before, tasks, proof)
                    && legacyEvidence(before, audits, after, proof.getEvidenceDigest());
        } catch (RuntimeException exception) {
            log.warn("库存补修关闭证明无法核验，rootTaskId={}", root.getId(), exception);
            return false;
        }
    }

    /**
     * 在全局调度锁内批量核验全部历史人工关闭根，不能仅检查最近一轮。
     */
    public void requirePriorClosures() {
        log.debug("开始核验历史补修关闭证明");
        // 1. 批量读取全部历史关闭根及关联任务和证明。
        // ponytail: 历史根最多1000条、关联任务合计最多20000条；超限拒绝，后续改为数据库游标分批核验。
        List<InventoryRepairTask> roots = taskMapper.selectList(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getDeleteFlag, 0).eq(InventoryRepairTask::getRepairType, 0)
                .eq(InventoryRepairTask::getErrorCode, "REPAIR_OPERATOR_CLOSED")
                .orderByAsc(InventoryRepairTask::getId).last("LIMIT 1001"));
        if (roots.isEmpty()) {
            return;
        }
        if (roots.size() > 1000) {
            throw new ServiceException(WmsErrorCode.WMS_REPAIR_CLOSURE_UNPROVEN, roots.get(0).getId());
        }
        List<Long> rootIds = roots.stream().map(InventoryRepairTask::getId).toList();
        List<InventoryRepairTask> allTasks = reconcileMapper.selectClosureTasks(rootIds);
        if (allTasks.size() < roots.size() || allTasks.size() > 20000) {
            throw new ServiceException(WmsErrorCode.WMS_REPAIR_CLOSURE_UNPROVEN, roots.get(0).getId());
        }
        List<InventoryRepairReconcileAudit> allAudits = reconcileMapper.selectAuditStats(
                allTasks.stream().map(InventoryRepairTask::getId).toList());
        Map<Long, InventoryRepairItem> proofs = reconcileMapper.selectClosureProofs(rootIds).stream()
                .collect(Collectors.toMap(InventoryRepairItem::getTaskId, Function.identity()));
        Map<Long, List<InventoryRepairReconcileAudit>> auditGroups = allAudits.stream()
                .collect(Collectors.groupingBy(InventoryRepairReconcileAudit::getTaskId));
        // 2. 仅在内存逐根核验，数据库访问在循环前完成。
        for (InventoryRepairTask root : roots) {
            String prefix = "global-" + root.getId() + "-";
            List<InventoryRepairTask> tasks = allTasks.stream().filter(t -> Objects.equals(t.getId(), root.getId())
                    || t.getRequestKey() != null && t.getRequestKey().startsWith(prefix)).toList();
            List<InventoryRepairReconcileAudit> audits = tasks.stream()
                    .flatMap(t -> auditGroups.getOrDefault(t.getId(), List.of()).stream()).toList();
            if (!valid(root, tasks, audits, proofs.get(root.getId()))) {
                log.warn("历史库存补修缺少可信关闭证明，禁止创建新轮，rootTaskId={}", root.getId());
                throw new ServiceException(WmsErrorCode.WMS_REPAIR_CLOSURE_UNPROVEN, root.getId());
            }
        }
        log.debug("历史补修关闭证明已核验，roots={}", roots.size());
    }

    private boolean legacyEvidence(List<InventoryRepairTask> before, List<InventoryRepairReconcileAudit> audits,
                                   JSONObject after, String evidenceDigest) {
        JSONArray stable = JSON.parseArray(digestService.canonicalize(before));
        for (int index = 0; index < stable.size(); index++) {
            stable.getJSONObject(index).remove("heartbeatAt");
            stable.getJSONObject(index).remove("updateTime");
        }
        String expected = digestService.digest(Map.of("tasks", stable, "audits", audits));
        JSONArray seals = after.getJSONArray("remotePageClosures");
        if (seals != null && !seals.isEmpty()) {
            expected = digestService.digest(Map.of("localEvidenceDigest", expected, "remotePageClosures", seals));
        }
        return Objects.equals(expected, evidenceDigest);
    }

    private boolean legacyTransition(List<InventoryRepairTask> before, List<InventoryRepairTask> tasks, InventoryRepairItem proof) {
        Map<Long, InventoryRepairTask> originals = before.stream()
                .collect(Collectors.toMap(InventoryRepairTask::getId, Function.identity()));
        for (InventoryRepairTask task : tasks) {
            InventoryRepairTask original = originals.get(task.getId());
            if (original == null) {
                return false;
            }
            JSONObject expected = JSON.parseObject(digestService.canonicalize(original));
            JSONObject actual = JSON.parseObject(digestService.canonicalize(task));
            if (active(original)) {
                if (!closed(task) || task.getFinishedAt() == null || task.getHeartbeatAt() == null
                        || !Objects.equals(task.getUpdateBy(), proof.getCreateBy())) {
                    return false;
                }
                // 仅收尾SQL允许改动的字段不参与原前像比较；身份、计数、游标、开始时间保持不变。
                for (String field : List.of("status", "errorCode", "finishedAt", "heartbeatAt", "updateTime", "updateBy")) {
                    expected.remove(field);
                    actual.remove(field);
                }
            }
            if (!Objects.equals(digestService.digest(expected), digestService.digest(actual))) {
                return false;
            }
        }
        return before.stream().anyMatch(this::active);
    }

    private boolean active(InventoryRepairTask task) {
        return task.getStatus() == null || List.of(0, 1, 5).contains(task.getStatus());
    }

    private boolean closed(InventoryRepairTask task) {
        return Objects.equals(task.getStatus(), 4) && "REPAIR_OPERATOR_CLOSED".equals(task.getErrorCode());
    }
}
