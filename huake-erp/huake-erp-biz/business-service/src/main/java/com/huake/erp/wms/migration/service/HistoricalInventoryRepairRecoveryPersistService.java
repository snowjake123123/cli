package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairPageClosure;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 在原组织执行锁内持久化未知页核对时钟及管理审计，取消证明与子任务收尾同事务提交。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairRecoveryPersistService {
    static final String AUDIT_REASON = "REPAIR_RECONCILIATION_AUDIT";
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final MigrationDigestService digestService;
    /**
     * 首次未知后的升级阈值，单位分钟；不是自动判定业务失败的期限。
     */
    @Value("${wms.migration.repair.reconciliation-timeout-minutes:10}")
    private long timeoutMinutes;

    /**
     * 固定首次未知时间，重启与心跳刷新均不重置；负步骤空间仅存管理事件。
     *
     * @param task      原页快照
     * @param attempted 是否开始一次原回执核对
     * @return 原页管理审计，任务已改变时返回null
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryRepairItem observe(InventoryRepairTask task, boolean attempted) {
        // 1. 原页身份必须仍为待核对；管理事件不占业务页摘要的唯一键。
        InventoryRepairTask current = taskMapper.selectById(task.getId());
        if (!samePage(task, current) || !Objects.equals(current.getStatus(), 5) || current.getFinishedAt() != null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now().withNano(0);
        InventoryRepairItem audit = find(task);
        if (audit == null) {
            audit = newAudit(current, now);
            if (itemMapper.insert(audit) != 1) {
                throw new IllegalStateException("REPAIR_RECOVERY_AUDIT_WRITE_FAILED");
            }
        }
        validateAudit(task, audit);
        JSONObject payload = JSON.parseObject(audit.getAfterPayload());
        if (attempted) {
            payload.put("checkCount", payload.getLongValue("checkCount") + 1);
            payload.put("lastCheckedAt", now.toString());
        }
        // 2. 到期只告警，保留status5、原游标与全部已确认计数。
        if (expired(audit, now) && !payload.containsKey("escalatedAt")) {
            payload.put("escalatedAt", now.toString());
            if (taskMapper.update(null, pageCondition(current)
                    .set(InventoryRepairTask::getErrorCode, "REPAIR_RECONCILIATION_TIMEOUT")) != 1) {
                throw new IllegalStateException("REPAIR_LOCAL_TASK_CHANGED");
            }
            log.warn("库存补修原页核对超过阈值，保留未知并升级取证，taskId={}，step={}，cursor={}，firstUnknownAt={}",
                    task.getId(), task.getCurrentStep(), task.getCursorId(), audit.getCreateTime());
        }
        save(audit, payload, now);
        return audit;
    }

    /**
     * 记录原回执归集成功，调用方与对象审计、游标共用一个本地事务。
     *
     * @param task 接受原页以前的快照
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirm(InventoryRepairTask task) {
        InventoryRepairItem audit = find(task);
        if (audit != null) {
            validateAudit(task, audit);
            JSONObject payload = JSON.parseObject(audit.getAfterPayload());
            payload.put("outcome", "PAGE_ACCEPTED");
            payload.put("resolvedAt", LocalDateTime.now().toString());
            save(audit, payload, LocalDateTime.now());
        }
    }

    /**
     * 只接受永久封存证明，CAS关闭一个原子任务；不关闭主任务，不伪造对象失败数。
     *
     * @param task 封存前原子任务快照
     * @param seal WMS已提交永久取消证明
     */
    @Transactional(rollbackFor = Exception.class)
    public void closeSealed(InventoryRepairTask task, InventoryRepairPageClosure seal) {
        // 1. 所有身份和页时钟重新读取，旧证明不能用于另一页或已改变任务。
        InventoryRepairTask current = taskMapper.selectById(task.getId());
        InventoryRepairItem audit = find(task);
        if (!samePage(task, current) || !Objects.equals(current.getStatus(), 5) || current.getFinishedAt() != null
                || !Objects.equals(seal.taskId(), current.getId())
                || !Objects.equals(seal.taskDigest(), digestService.digest(current))
                || seal.receiptDigest() == null || !seal.receiptDigest().matches("[a-f0-9]{64}")
                || !Objects.equals(current.getMode(), 1) || !List.of(3, 4, 5, 8).contains(current.getRepairType())
                || audit == null || !expired(audit, LocalDateTime.now())) {
            throw new IllegalStateException("REPAIR_RECOVERY_CLOSURE_UNPROVEN");
        }
        validateAudit(task, audit);
        // 2. 取消屏障已在WMS提交；原任务失败与页管理证明必须同生共死。
        LocalDateTime now = LocalDateTime.now().withNano(0);
        if (taskMapper.update(null, pageCondition(current)
                .eq(InventoryRepairTask::getScannedCount, current.getScannedCount())
                .eq(InventoryRepairTask::getRepairedCount, current.getRepairedCount())
                .eq(InventoryRepairTask::getSkippedCount, current.getSkippedCount())
                .eq(InventoryRepairTask::getBlockedCount, current.getBlockedCount())
                .set(InventoryRepairTask::getStatus, 4)
                .set(InventoryRepairTask::getErrorCode, "REPAIR_RECONCILIATION_CANCELLED")
                .set(InventoryRepairTask::getFinishedAt, now).set(InventoryRepairTask::getHeartbeatAt, now)) != 1) {
            throw new IllegalStateException("REPAIR_LOCAL_TASK_CHANGED");
        }
        JSONObject payload = JSON.parseObject(audit.getAfterPayload());
        payload.put("outcome", "PAGE_PERMANENTLY_CANCELLED");
        payload.put("resolvedAt", now.toString());
        payload.put("cancellationDigest", seal.receiptDigest());
        payload.put("taskDigest", seal.taskDigest());
        save(audit, payload, now);
        log.warn("库存补修原页已永久封存并准备收尾，taskId={}，cursor={}，receiptDigest={}",
                task.getId(), task.getCursorId(), seal.receiptDigest());
    }

    /**
     * 使用持久首次未知时间计时，旧任务首次观察时建钟，不从任务开始时间反推。
     */
    boolean expired(InventoryRepairItem audit, LocalDateTime now) {
        return audit != null && audit.getCreateTime() != null
                && !now.isBefore(audit.getCreateTime().plusMinutes(Math.max(1, timeoutMinutes)));
    }

    private boolean samePage(InventoryRepairTask expected, InventoryRepairTask current) {
        return current != null && Objects.equals(current.getDeleteFlag(), 0)
                && Objects.equals(expected.getId(), current.getId())
                && Objects.equals(expected.getTenantId(), current.getTenantId())
                && Objects.equals(expected.getOrgId(), current.getOrgId())
                && Objects.equals(expected.getCreateBy(), current.getCreateBy())
                && Objects.equals(expected.getRequestKey(), current.getRequestKey())
                && Objects.equals(expected.getPrecheckTaskId(), current.getPrecheckTaskId())
                && Objects.equals(expected.getRequestDigest(), current.getRequestDigest())
                && Objects.equals(expected.getScopePayload(), current.getScopePayload())
                && Objects.equals(expected.getRepairType(), current.getRepairType())
                && Objects.equals(expected.getMode(), current.getMode())
                && Objects.equals(expected.getCurrentStep(), current.getCurrentStep())
                && Objects.equals(expected.getCursorId(), current.getCursorId());
    }

    private InventoryRepairItem find(InventoryRepairTask task) {
        return itemMapper.selectOne(new LambdaQueryWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getTaskId, task.getId()).eq(InventoryRepairItem::getTenantId, task.getTenantId())
                .eq(InventoryRepairItem::getOrgId, task.getOrgId()).eq(InventoryRepairItem::getDeleteFlag, 0)
                .eq(InventoryRepairItem::getStep, -task.getCurrentStep() - 1)
                .eq(InventoryRepairItem::getTargetId, -task.getCursorId() - 1));
    }

    private InventoryRepairItem newAudit(InventoryRepairTask task, LocalDateTime now) {
        InventoryRepairItem audit = new InventoryRepairItem();
        audit.setTaskId(task.getId());
        audit.setTenantId(task.getTenantId());
        audit.setOrgId(task.getOrgId());
        audit.setCreateBy(task.getCreateBy());
        audit.setUpdateBy(task.getCreateBy());
        audit.setCreateTime(now);
        audit.setUpdateTime(now);
        audit.setDeleteFlag(0);
        audit.setStep(-task.getCurrentStep() - 1);
        audit.setTargetId(-task.getCursorId() - 1);
        audit.setStatus(0);
        audit.setReasonCode(AUDIT_REASON);
        audit.setUpdatedRows(0);
        audit.setBeforePayload(digestService.canonicalize(task));
        JSONObject payload = new JSONObject();
        payload.put("version", 1);
        payload.put("firstUnknownAt", now.toString());
        payload.put("checkCount", 0);
        payload.put("outcome", "RESULT_UNKNOWN");
        audit.setAfterPayload(digestService.canonicalize(payload));
        audit.setEvidenceDigest(digestService.digest(payload));
        return audit;
    }

    private void validateAudit(InventoryRepairTask task, InventoryRepairItem audit) {
        if (!AUDIT_REASON.equals(audit.getReasonCode()) || !Objects.equals(audit.getStatus(), 0)
                || !Objects.equals(audit.getUpdatedRows(), 0)
                || !samePage(task, JSON.parseObject(audit.getBeforePayload(), InventoryRepairTask.class))
                || !Objects.equals(audit.getEvidenceDigest(), digestService.digest(JSON.parse(audit.getAfterPayload())))
                || !Objects.equals(audit.getCreateTime(), LocalDateTime.parse(
                JSON.parseObject(audit.getAfterPayload()).getString("firstUnknownAt")))) {
            throw new IllegalStateException("REPAIR_RECOVERY_AUDIT_INVALID");
        }
    }

    private void save(InventoryRepairItem audit, JSONObject payload, LocalDateTime now) {
        String beforeDigest = audit.getEvidenceDigest();
        audit.setAfterPayload(digestService.canonicalize(payload));
        audit.setEvidenceDigest(digestService.digest(payload));
        audit.setUpdateTime(now);
        if (itemMapper.update(audit, new LambdaUpdateWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getId, audit.getId()).eq(InventoryRepairItem::getTenantId, audit.getTenantId())
                .eq(InventoryRepairItem::getOrgId, audit.getOrgId()).eq(InventoryRepairItem::getEvidenceDigest, beforeDigest)) != 1) {
            throw new IllegalStateException("REPAIR_RECOVERY_AUDIT_WRITE_FAILED");
        }
    }

    private LambdaUpdateWrapper<InventoryRepairTask> pageCondition(InventoryRepairTask task) {
        return new LambdaUpdateWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, task.getId()).eq(InventoryRepairTask::getTenantId, task.getTenantId())
                .eq(InventoryRepairTask::getOrgId, task.getOrgId()).eq(InventoryRepairTask::getDeleteFlag, 0)
                .eq(InventoryRepairTask::getStatus, 5).isNull(InventoryRepairTask::getFinishedAt)
                .eq(InventoryRepairTask::getCurrentStep, task.getCurrentStep()).eq(InventoryRepairTask::getCursorId, task.getCursorId())
                .eq(InventoryRepairTask::getRequestDigest, task.getRequestDigest());
    }
}
