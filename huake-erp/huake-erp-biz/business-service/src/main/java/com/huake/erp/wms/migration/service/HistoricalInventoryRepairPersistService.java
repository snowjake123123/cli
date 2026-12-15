package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 库存补修审计与游标的本地原子保存，远程调用在事务外完成。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairPersistService {

    /**
     * 心跳过期阈值（分钟）。必须明显大于最长单页执行时间：大组织的成本页单页可达数分钟，
     * 阈值过小会把仍在正常计算的页判成僵尸页并整页回滚。
     */
    private static final int STALE_MINUTES = 15;

    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final MigrationDigestService digestService;
    private final HistoricalInventoryRepairRecoveryPersistService recoveryPersistService;

    /**
     * 原预检页的接受与人工恢复证据同事务提交，失败不留下已恢复的审计或游标。
     *
     * @param task       原子任务及原页身份，仅类型3、mode=0
     * @param result     WMS原身份持久化回执
     * @param steps      原任务步骤
     * @param management 已核验的管理摘要与操作原因
     */
    @Transactional(rollbackFor = Exception.class)
    public void acceptResumedPrecheckPage(InventoryRepairTask task, InventoryRepairBatchRespDto result,
                                          List<Integer> steps, InventoryRepairReconcileReqVo management) {
        // 1. 恢复能力不能接收任何业务写入回执，完整页结构仍由统一接受流程校验。
        if (!Objects.equals(task.getRepairType(), 3) || !Objects.equals(task.getMode(), 0)
                || result == null || result.getItems() == null
                || result.getItems().stream().anyMatch(item -> item == null || item.getUpdatedRows() == null || item.getUpdatedRows() != 0)) {
            throw new IllegalStateException("REPAIR_REMOTE_PAGE_INVALID");
        }
        int originalStep = steps.get(task.getCurrentStep());
        long originalCursor = task.getCursorId();
        String evidence = JSON.toJSONString(Map.of("action", 2, "operatorId", task.getCreateBy(),
                "reason", management.getReason(), "evidenceDigest", management.getExpectedDigest(),
                "taskId", task.getId(), "requestDigest", task.getRequestDigest(),
                "step", originalStep, "cursorId", originalCursor, "mode", 0));
        // 2. 自调用处于本方法声明式事务内；原对象审计、页摘要、游标及恢复证据全部同生共死。
        acceptPage(task, result, steps);
        if (itemMapper.update(null, new LambdaUpdateWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getTaskId, task.getId()).eq(InventoryRepairItem::getTenantId, task.getTenantId())
                .eq(InventoryRepairItem::getOrgId, task.getOrgId()).eq(InventoryRepairItem::getStep, originalStep)
                .eq(InventoryRepairItem::getTargetId, -originalCursor - 1).eq(InventoryRepairItem::getDeleteFlag, 0)
                .eq(InventoryRepairItem::getReasonCode, "REPAIR_PAGE_SUMMARY")
                .set(InventoryRepairItem::getBeforePayload, evidence)) != 1) {
            throw new IllegalStateException("REPAIR_LOCAL_AUDIT_WRITE_FAILED");
        }
        log.info("库存补修原预检页与恢复证据已准备提交，taskId={}，step={}，cursor={}，digest={}",
                task.getId(), originalStep, originalCursor, management.getExpectedDigest());
    }

    /**
     * 接收已提交的远程页，同事务保存明细、统计和游标。
     *
     * @param task   当前任务快照
     * @param result 远程持久化页
     * @param steps  此任务确定的阶段列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void acceptPage(InventoryRepairTask task, InventoryRepairBatchRespDto result, List<Integer> steps) {
        validatePage(task, result, steps);
        InventoryRepairTask original = new InventoryRepairTask();
        BeanUtils.copyProperties(task, original);
        long originalCursor = task.getCursorId();
        int originalStep = task.getCurrentStep();
        List<InventoryRepairItem> items = result.getItems().stream().map(row -> {
            InventoryRepairItem item = toItem(task, row);
            if (Objects.equals(result.getResponseVersion(), 2)) {
                item.setBeforePayload(HistoricalInventoryRepairReceiptSupport.reference(result, row, 0));
                item.setAfterPayload(HistoricalInventoryRepairReceiptSupport.reference(result, row, 1));
            }
            return item;
        }).toList();
        List<InventoryRepairItem> auditRows = new ArrayList<>(items);
        // 页摘要与对象审计、游标同事务，公开统计只读取小摘要，不重复扫描对象的大JSON。
        auditRows.add(summary(task, result.getItems(), steps.get(originalStep), originalCursor));
        // 类型7只压缩传输参数；数据库校验还原原文，仍与业务和游标同一事务。
        boolean saved = Objects.equals(task.getRepairType(), 7)
                ? itemMapper.insertCompressedItems(auditRows) : itemMapper.insertItems(auditRows);
        if (!saved) {
            throw new IllegalStateException("REPAIR_LOCAL_AUDIT_WRITE_FAILED");
        }
        long repaired = result.getItems().stream().filter(row -> row.getStatus() == 1).count();
        long skipped = result.getItems().stream().filter(row -> row.getStatus() == 2).count();
        long blocked = result.getItems().stream().filter(row -> row.getStatus() == 3 || row.getStatus() == 4).count();
        task.setScannedCount(task.getScannedCount() + items.size());
        task.setRepairedCount(task.getRepairedCount() + repaired);
        task.setSkippedCount(task.getSkippedCount() + skipped);
        task.setBlockedCount(task.getBlockedCount() + blocked);
        task.setCursorId(result.getNextCursorId());
        // 页已确认后重新排队；执行中状态只表示当前页可能已有远程写入。
        task.setStatus(0);
        if (Boolean.TRUE.equals(result.getFinished())) {
            task.setCurrentStep(task.getCurrentStep() + 1);
            task.setCursorId(0L);
            if (task.getCurrentStep() == steps.size()) {
                task.setStatus(finalStatus(task));
                task.setFinishedAt(LocalDateTime.now());
            }
        }
        task.setHeartbeatAt(LocalDateTime.now());
        task.setErrorCode(null);
        LambdaUpdateWrapper<InventoryRepairTask> condition = new LambdaUpdateWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, task.getId()).eq(InventoryRepairTask::getStatus, 1)
                .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                .eq(InventoryRepairTask::getCursorId, originalCursor).eq(InventoryRepairTask::getCurrentStep, originalStep)
                .set(InventoryRepairTask::getErrorCode, null);
        if (taskMapper.update(task, condition) != 1) {
            throw new IllegalStateException("REPAIR_LOCAL_TASK_CHANGED");
        }
        if (original.getErrorCode() != null) {
            recoveryPersistService.confirm(original);
        }
    }

    private int finalStatus(InventoryRepairTask task) {
        if (task.getBlockedCount() == 0) {
            return 2;
        }
        // 全部对象执行失败不能显示“部分通过”；对象审计在同事务内已可查询。
        if (task.getScannedCount() > 0 && task.getRepairedCount() == 0 && task.getSkippedCount() == 0
                && itemMapper.selectCount(new LambdaQueryWrapper<InventoryRepairItem>()
                .eq(InventoryRepairItem::getTaskId, task.getId()).eq(InventoryRepairItem::getTenantId, task.getTenantId())
                .eq(InventoryRepairItem::getOrgId, task.getOrgId()).gt(InventoryRepairItem::getTargetId, 0)
                .ne(InventoryRepairItem::getStatus, 4)) == 0) {
            return 4;
        }
        return 3;
    }

    private void validatePage(InventoryRepairTask task, InventoryRepairBatchRespDto result, List<Integer> steps) {
        if (result == null || Boolean.TRUE.equals(result.getCancelled()) || result.getItems() == null || result.getFinished() == null
                || result.getNextCursorId() == null || task.getCurrentStep() < 0 || task.getCurrentStep() >= steps.size()
                || result.getItems().size() > 100) {
            throw new IllegalStateException("REPAIR_REMOTE_PAGE_INVALID");
        }
        List<InventoryRepairItemRespDto> items = result.getItems();
        boolean invalid = items.stream().anyMatch(row -> row == null || row.getTargetId() == null
                || row.getTargetId() <= task.getCursorId() || row.getTargetId() > result.getNextCursorId()
                || !Objects.equals(row.getStep(), steps.get(task.getCurrentStep())) || row.getStatus() == null
                || row.getStatus() < 1 || row.getStatus() > 6 || row.getStatus() == 5
                || task.getMode() == 0 && row.getStatus() == 1 || task.getMode() == 1 && row.getStatus() == 6);
        if (invalid || items.stream().map(InventoryRepairItemRespDto::getTargetId).distinct().count() != items.size()
                || items.isEmpty() && (!result.getFinished() || !Objects.equals(result.getNextCursorId(), task.getCursorId()))
                || !items.isEmpty() && !Objects.equals(result.getNextCursorId(),
                items.stream().map(InventoryRepairItemRespDto::getTargetId).max(Long::compareTo).orElseThrow())) {
            throw new IllegalStateException("REPAIR_REMOTE_PAGE_INVALID");
        }
        HistoricalInventoryRepairReceiptSupport.validate(task, result, steps.get(task.getCurrentStep()));
    }

    /**
     * 将未知结果保留为待核对，不填写完成时间，也不推进原页游标。
     *
     * @param task 原页任务身份
     * @param code 待核对原因
     */
    @Transactional(rollbackFor = Exception.class)
    public void uncertain(InventoryRepairTask task, String code) {
        int changed = taskMapper.update(null, new LambdaUpdateWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, task.getId()).in(InventoryRepairTask::getStatus, 0, 1)
                .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                .eq(InventoryRepairTask::getCurrentStep, task.getCurrentStep()).eq(InventoryRepairTask::getCursorId, task.getCursorId())
                .set(InventoryRepairTask::getStatus, 5).set(InventoryRepairTask::getErrorCode, code)
                .set(InventoryRepairTask::getFinishedAt, null));
        if (changed == 1) {
            recoveryPersistService.observe(task, false);
        }
    }

    /**
     * 事务完成回调已经确认本地页整页回滚，按原任务和游标记录确定失败。
     *
     * @param task 原页任务身份
     * @param code 可追溯的原始错误码
     */
    @Transactional(rollbackFor = Exception.class)
    public void failRolledBack(InventoryRepairTask task, String code) {
        failConfirmed(task, code);
    }

    /**
     * 仅将确认尚未发送业务执行的来源读取或请求编码失败记为失败，避免等待不存在的远程回执。
     *
     * @param task 原页身份及游标
     * @param code 已知失败原因
     */
    @Transactional(rollbackFor = Exception.class)
    public void failBeforeDispatch(InventoryRepairTask task, String code) {
        failConfirmed(task, code);
    }

    /**
     * 已知未提交业务页的统一失败CAS；保持原阶段、游标与任务身份。
     */
    private void failConfirmed(InventoryRepairTask task, String code) {
        taskMapper.update(null, new LambdaUpdateWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, task.getId()).eq(InventoryRepairTask::getStatus, 1)
                .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                .eq(InventoryRepairTask::getCurrentStep, task.getCurrentStep()).eq(InventoryRepairTask::getCursorId, task.getCursorId())
                .set(InventoryRepairTask::getStatus, 4).set(InventoryRepairTask::getErrorCode, code)
                .set(InventoryRepairTask::getHeartbeatAt, LocalDateTime.now())
                .set(InventoryRepairTask::getFinishedAt, LocalDateTime.now()));
    }

    /**
     * 批量标记失去心跳的任务，不能自动判失败后换新操作身份。
     *
     * <p>必须排除本实例正在执行的任务：worker 线程执行长页期间不做页级提交，
     * 心跳由 {@code HistoricalInventoryRepairTaskService#heartbeat} 续期；若调度线程
     * 被同步长任务占满导致续期延迟，未排除会把本机正在跑的有效页误标为过期，
     * 页提交后状态 CAS 失败整页回滚，形成大组织永远跑不完的活锁。</p>
     *
     * @param excludeTaskIds 本实例正在执行、不得标记为过期的任务主键，可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void markStale(Collection<Long> excludeTaskIds) {
        LambdaUpdateWrapper<InventoryRepairTask> wrapper = new LambdaUpdateWrapper<InventoryRepairTask>()
                .ne(InventoryRepairTask::getRepairType, 0)
                .eq(InventoryRepairTask::getStatus, 1)
                .lt(InventoryRepairTask::getHeartbeatAt, LocalDateTime.now().minusMinutes(STALE_MINUTES))
                .set(InventoryRepairTask::getStatus, 5)
                .set(InventoryRepairTask::getFinishedAt, null)
                .set(InventoryRepairTask::getErrorCode, "REPAIR_HEARTBEAT_EXPIRED");
        if (excludeTaskIds != null && !excludeTaskIds.isEmpty()) {
            wrapper.notIn(InventoryRepairTask::getId, excludeTaskIds);
        }
        int rows = taskMapper.update(null, wrapper);
        if (rows > 0) {
            log.warn("已标记失去心跳的补修任务为待核对，count={}，排除本实例执行中任务 {} 个",
                    rows, excludeTaskIds == null ? 0 : excludeTaskIds.size());
        }
    }

    private InventoryRepairItem summary(InventoryRepairTask task, List<InventoryRepairItemRespDto> rows, int step, long cursor) {
        Map<String, JSONObject> groups = new LinkedHashMap<>();
        boolean complete = true;
        for (InventoryRepairItemRespDto row : rows) {
            JSONObject payload = row.getAfterPayload() == null ? null : JSON.parseObject(row.getAfterPayload());
            JSONArray issues = payload != null && payload.get("issues") instanceof JSONArray values ? values : null;
            Set<String> codes = new LinkedHashSet<>(HistoricalInventoryRepairReceiptSupport.issueCodes(row));
            if (issues != null) {
                for (int index = 0; index < issues.size(); index++) {
                    String code = issues.getJSONObject(index).getString("code");
                    if (code != null && !code.isBlank()) {
                        codes.add(code);
                    }
                }
            }
            if (codes.isEmpty() && row.getStatus() != 2) {
                complete = false;
                codes.add(row.getReasonCode() == null || row.getReasonCode().isBlank()
                        ? "REPAIR_UNCLASSIFIED" : row.getReasonCode());
            }
            for (String code : codes) {
                JSONObject group = groups.computeIfAbsent(row.getStatus() + ":" + code, key -> {
                    JSONObject value = new JSONObject();
                    value.put("status", row.getStatus());
                    value.put("code", code);
                    value.put("objectCount", 0L);
                    return value;
                });
                group.put("objectCount", group.getLongValue("objectCount") + 1);
            }
        }
        JSONObject payload = new JSONObject();
        payload.put("summaryVersion", 1);
        payload.put("objectCount", rows.size());
        payload.put("blockedObjectCount", rows.stream().filter(row -> row.getStatus() == 3).count());
        payload.put("failedObjectCount", rows.stream().filter(row -> row.getStatus() == 4).count());
        payload.put("diagnosticsComplete", complete);
        payload.put("reasonStats", new ArrayList<>(groups.values()));
        InventoryRepairItemRespDto metadata = new InventoryRepairItemRespDto();
        metadata.setStep(step);
        metadata.setTargetId(-cursor - 1);
        metadata.setStatus(0);
        metadata.setUpdatedRows(0);
        metadata.setReasonCode("REPAIR_PAGE_SUMMARY");
        metadata.setBeforePayload("{}");
        metadata.setAfterPayload(JSON.toJSONString(payload));
        metadata.setEvidenceDigest(digestService.digestPayload(metadata.getAfterPayload()));
        return toItem(task, metadata);
    }

    private InventoryRepairItem toItem(InventoryRepairTask task, InventoryRepairItemRespDto row) {
        InventoryRepairItem item = new InventoryRepairItem();
        BeanUtils.copyProperties(row, item);
        item.setTaskId(task.getId());
        item.setTenantId(task.getTenantId());
        item.setOrgId(task.getOrgId());
        item.setCreateBy(task.getCreateBy());
        item.setUpdateBy(task.getCreateBy());
        item.setCreateTime(LocalDateTime.now());
        item.setUpdateTime(item.getCreateTime());
        item.setDeleteFlag(0);
        return item;
    }
}
