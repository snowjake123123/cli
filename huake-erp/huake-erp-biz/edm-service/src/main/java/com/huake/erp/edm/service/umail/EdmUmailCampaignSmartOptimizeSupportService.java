package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTemplateMapper;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailYesNoEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * UMail营销活动智能优选支撑服务
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Slf4j
@Service
public class EdmUmailCampaignSmartOptimizeSupportService {

    private static final int TEMPLATE_OPTIMIZE_ACTIVE = 0;
    private static final int TEMPLATE_OPTIMIZE_ELIMINATED = 1;
    private static final int DEFAULT_OBSERVE_WINDOW_MINUTES = 120;

    @Value("${umail.smart-optimize.observe-window-minutes:120}")
    private Integer smartOptimizeObserveWindowMinutes;

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignTemplateMapper campaignTemplateMapper;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignGroupMemberMapper groupSnapshotMapper;

    @Resource
    private EdmUmailCampaignRecipientSupportService recipientSupportService;

    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;

    @Resource
    private EdmUmailCampaignProgressSupportService campaignProgressSupportService;

    @Resource
    private EdmUmailCampaignOperateLockSupportService campaignOperateLockSupportService;

    /**
     * 启动前校验智能优选运行参数
     */
    public BaseResult<Void> validateSmartOptimizeRuntime(EdmUmailCampaign campaign, int templateCount, long totalRecipients) {
        if (!EdmUmailYesNoEnum.isYes(campaign.getSmartOptimizeEnabled())) {
            return BaseResult.ofSuccess();
        }
        if (!EdmUmailYesNoEnum.isYes(campaign.getAbEnabled())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_OPTIMIZE_AB_REQUIRED);
        }
        if (campaign.getTraceType() == null || campaign.getTraceType() == 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_OPTIMIZE_TRACE_REQUIRED);
        }
        if (campaign.getSmartEvaluateCount() == null
                || campaign.getSmartEvaluateCount() <= 0
                || campaign.getSmartEvaluateCount() > 999999) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_EVALUATE_COUNT_INVALID);
        }
        if (campaign.getSmartEvaluateCount() >= totalRecipients) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_EVALUATE_COUNT_TOO_LARGE);
        }
        if (campaign.getSmartKeepTemplateCount() == null
                || campaign.getSmartKeepTemplateCount() <= 0
                || campaign.getSmartKeepTemplateCount() >= templateCount) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_KEEP_TEMPLATE_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 智能优选首次启动仅发送首批评估数据，剩余批次由智能优选定时任务推进
     */
    public List<EdmUmailCampaignTask> buildSmartOptimizeInitialLocalTasks(EdmUmailCampaign campaign,
                                                                          List<EdmUmailCampaignTemplate> templates,
                                                                          List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                                          boolean groupMode, int batchNo) {
        return buildSmartOptimizeInitialLocalTasks(campaign, templates, orderedRecipients, groupMode, batchNo, 0);
    }

    /**
     * 智能优选重建首批本地任务，allocatedCount 用于恢复时跳过已发送部分
     */
    public List<EdmUmailCampaignTask> buildSmartOptimizeInitialLocalTasks(EdmUmailCampaign campaign,
                                                                          List<EdmUmailCampaignTemplate> templates,
                                                                          List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                                          boolean groupMode, int batchNo,
                                                                          long allocatedCount) {
        resetTemplateOptimizeStatus(templates);
        return buildSmartOptimizeBatchLocalTasks(campaign, templates, orderedRecipients, groupMode, batchNo, allocatedCount);
    }

    /**
     * 仅用于恢复前营销点数预估，不落库重置模板智能优选状态
     */
    public List<EdmUmailCampaignTask> previewSmartOptimizeInitialLocalTasks(EdmUmailCampaign campaign,
                                                                            List<EdmUmailCampaignTemplate> templates,
                                                                            List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                                            boolean groupMode, int batchNo,
                                                                            long allocatedCount) {
        if (CollUtil.isEmpty(templates)) {
            return new ArrayList<>();
        }
        templates.stream()
                .filter(Objects::nonNull)
                .forEach(template -> template.setOptimizeStatus(TEMPLATE_OPTIMIZE_ACTIVE));
        return buildSmartOptimizeBatchLocalTasks(campaign, templates, orderedRecipients, groupMode, batchNo, allocatedCount);
    }

    /**
     * 智能优选推进：仅首轮评估一次，观察窗结束后直接按首轮结果发送全部剩余收件人
     */
    public EdmUmailCampaignSmartOptimizeAdvanceResultEnum advanceSmartOptimize(Long campaignId) {
        EdmUmailCampaign campaign = campaignMapper.selectById(campaignId);
        if (campaign == null
                || !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())
                || !EdmUmailYesNoEnum.isYes(campaign.getSmartOptimizeEnabled())) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTemplate::getId));
        if (CollUtil.isEmpty(templates)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTask::getBatchNo, EdmUmailCampaignTask::getId));
        if (CollUtil.isEmpty(tasks)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        List<EdmUmailCampaignTask> latestBatchTasks = findLatestEffectiveBatchTasks(tasks);
        if (CollUtil.isEmpty(latestBatchTasks)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }
        if (!isLatestBatchSendFinished(latestBatchTasks)) {
            log.info("智能优选最新批次尚未发送完成，等待下轮推进: campaignId={}", campaignId);
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        List<EdmUmailCampaignGroupMember> allSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignGroupMember::getId));
        BaseResult<Void> snapshotTargetResult = recipientSupportService.validateSnapshotTargetSelection(allSnapshots);
        if (!snapshotTargetResult.isSuccess()) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        boolean groupMode = recipientSupportService.hasGroupSnapshots(allSnapshots);
        List<EdmUmailCampaignGroupMember> orderedRecipients = groupMode
                ? recipientSupportService.flattenOrderedGroupMemberMap(
                recipientSupportService.buildOrderedGroupMemberMap(allSnapshots))
                : recipientSupportService.distinctMembersByMail(allSnapshots);
        if (CollUtil.isEmpty(orderedRecipients)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }

        long allocatedCount = countAllocatedRecipients(tasks);
        if (allocatedCount >= orderedRecipients.size()) {
            if (!campaignProgressSupportService.isAllEffectiveTasksSendFinished(tasks)) {
                log.info("智能优选活动已完成全部收件人分配，但仍有任务未发送完成: campaignId={}", campaignId);
                return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
            }
            if (!campaignProgressSupportService.isAllEffectiveRemoteTaskStatReady(tasks)) {
                log.info("智能优选活动已完成全部收件人分配，等待最终统计回写: campaignId={}", campaignId);
                return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.WAITING_STAT_SYNC;
            }
            log.info("智能优选活动已完成全部收件人分配，进入最终收口: campaignId={}", campaignId);
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.READY_TO_FINISH;
        }

        boolean statReady = isLatestBatchStatReady(latestBatchTasks);
        boolean observationWindowElapsed = isLatestBatchObservationWindowElapsed(latestBatchTasks);
        if (!observationWindowElapsed) {
            if (!statReady) {
                log.info("智能优选首轮发送已完成但统计尚未回写: campaignId={}", campaignId);
                return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.WAITING_STAT_SYNC;
            }
            log.info("智能优选最新批次统计已回写，但观察窗尚未结束: campaignId={}", campaignId);
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.WAITING_OBSERVATION_WINDOW;
        }
        if (!statReady) {
            log.info("智能优选观察窗已结束，按当前已同步统计强制进入最终决策: campaignId={}", campaignId);
        }

        List<EdmUmailCampaignTemplate> activeTemplates = filterActiveTemplates(templates);
        if (CollUtil.isEmpty(activeTemplates)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }
        applyFinalWinningTemplates(campaign, activeTemplates, tasks);

        int latestBatchNo = latestBatchNo(latestBatchTasks);
        List<EdmUmailCampaignTask> localTasks = buildSmartOptimizeBatchLocalTasks(
                campaign, templates, orderedRecipients, groupMode, latestBatchNo + 1, allocatedCount);
        if (CollUtil.isEmpty(localTasks)) {
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }
        dispatchSupportService.fillLocalTaskEstimatedQuota(localTasks, templates);
        if (!dispatchSupportService.freezeLocalTaskQuota(campaign, localTasks)) {
            pauseCampaignForQuotaInsufficient(campaignId);
            return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION;
        }
        try {
            dispatchSupportService.saveLocalTasks(localTasks);
        } catch (Exception e) {
            dispatchSupportService.releaseFrozenLocalTaskQuota(campaign, localTasks);
            throw e;
        }
        log.info("智能优选首轮评估结束，已创建最终批次任务: campaignId={}, batchNo={}", campaignId, latestBatchNo + 1);
        return EdmUmailCampaignSmartOptimizeAdvanceResultEnum.CREATED_NEW_TASKS;
    }

    /**
     * 重置模板智能优选状态，确保草稿重新启动时从头开始评估
     */
    public void resetTemplateOptimizeStatus(List<EdmUmailCampaignTemplate> templates) {
        if (CollUtil.isEmpty(templates)) {
            return;
        }
        for (EdmUmailCampaignTemplate template : templates) {
            if (template == null || Objects.equals(template.getOptimizeStatus(), TEMPLATE_OPTIMIZE_ACTIVE)) {
                continue;
            }
            template.setOptimizeStatus(TEMPLATE_OPTIMIZE_ACTIVE);
            campaignTemplateMapper.updateById(template);
        }
    }

    /**
     * 智能优选推进时如果新批次冻结失败，直接暂停活动，避免继续留在发送中空转
     */
    private void pauseCampaignForQuotaInsufficient(Long campaignId) {
        RLock operateLock = campaignOperateLockSupportService.tryLockForOperate(campaignId);
        if (operateLock == null) {
            log.warn("智能优选批次冻结失败后未获取到活动操作锁，暂停留待下一轮处理: campaignId={}", campaignId);
            return;
        }
        try {
            EdmUmailCampaign latestCampaign = campaignMapper.selectById(campaignId);
            if (latestCampaign == null
                    || !Objects.equals(latestCampaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
                return;
            }
            latestCampaign.setStatus(EdmUmailCampaignStatusEnum.PAUSED.getKey());
            latestCampaign.setPauseTemplateChanged(0);
            latestCampaign.setUpdateTime(new Date());
            campaignMapper.updateById(latestCampaign);
            log.warn("智能优选新批次预估冻结失败，系统自动暂停活动: campaignId={}", campaignId);
        } finally {
            campaignOperateLockSupportService.unlockQuietly(operateLock);
        }
    }

    /**
     * 智能优选按批次创建任务：评估阶段只发 N 封，保留阶段发送全部剩余收件人
     */
    private List<EdmUmailCampaignTask> buildSmartOptimizeBatchLocalTasks(EdmUmailCampaign campaign,
                                                                         List<EdmUmailCampaignTemplate> templates,
                                                                         List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                                         boolean groupMode, int batchNo,
                                                                         long allocatedCount) {
        List<EdmUmailCampaignTask> localTasks = new ArrayList<>();
        List<EdmUmailCampaignTemplate> activeTemplates = filterActiveTemplates(templates);
        if (CollUtil.isEmpty(activeTemplates) || CollUtil.isEmpty(orderedRecipients)) {
            return localTasks;
        }
        int recipientTotal = orderedRecipients.size();
        if (allocatedCount >= recipientTotal) {
            return localTasks;
        }

        int remainingCount = (int) (recipientTotal - allocatedCount);
        int batchSize = resolveSmartBatchSize(campaign, batchNo, remainingCount);
        if (batchSize <= 0) {
            return localTasks;
        }

        int startIndex = (int) allocatedCount;
        int endIndex = Math.min(recipientTotal, startIndex + batchSize);
        List<EdmUmailCampaignGroupMember> batchMembers = new ArrayList<>(orderedRecipients.subList(startIndex, endIndex));
        Map<Long, List<EdmUmailCampaignGroupMember>> templateMemberMap =
                splitMembersByActiveTemplate(batchMembers, activeTemplates);
        if (!groupMode) {
            int templateStartIndex = startIndex;
            for (EdmUmailCampaignTemplate template : activeTemplates) {
                List<EdmUmailCampaignGroupMember> members = templateMemberMap.get(template.getId());
                if (CollUtil.isEmpty(members)) {
                    continue;
                }
                int templateEndIndex = templateStartIndex + members.size();
                localTasks.addAll(dispatchSupportService.buildLocalTaskPlansForRecipientMode(
                        campaign, List.of(template), members, false, batchNo, templateStartIndex));
                templateStartIndex = templateEndIndex;
            }
            return localTasks;
        }
        Map<Long, Integer> groupAllocatedMap = countGroupAllocatedBeforeIndex(orderedRecipients, startIndex);
        for (EdmUmailCampaignTemplate template : activeTemplates) {
            List<EdmUmailCampaignGroupMember> members = templateMemberMap.get(template.getId());
            if (CollUtil.isEmpty(members)) {
                continue;
            }
            LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> groupMemberMap = members.stream()
                    .collect(Collectors.groupingBy(EdmUmailCampaignGroupMember::getGroupId,
                            LinkedHashMap::new, Collectors.toList()));
            localTasks.addAll(dispatchSupportService.buildLocalTaskPlansForGroupMode(
                    campaign, List.of(template), groupMemberMap, groupAllocatedMap, false, batchNo));
            for (Map.Entry<Long, List<EdmUmailCampaignGroupMember>> entry : groupMemberMap.entrySet()) {
                groupAllocatedMap.compute(entry.getKey(), (groupId, currentValue) ->
                        (currentValue == null ? 0 : currentValue) + entry.getValue().size());
            }
        }
        return localTasks;
    }

    /**
     * 获取当前仍参与智能优选的模板
     */
    private List<EdmUmailCampaignTemplate> filterActiveTemplates(List<EdmUmailCampaignTemplate> templates) {
        if (CollUtil.isEmpty(templates)) {
            return List.of();
        }
        return templates.stream()
                .filter(Objects::nonNull)
                .filter(template -> !Objects.equals(template.getOptimizeStatus(), TEMPLATE_OPTIMIZE_ELIMINATED))
                .collect(Collectors.toList());
    }

    /**
     * 计算智能优选本批次发送量：
     * 1. 首批评估阶段只发 N 封
     * 2. 后续最终批次一次性发送全部剩余收件人
     */
    private int resolveSmartBatchSize(EdmUmailCampaign campaign, int batchNo, int remainingCount) {
        if (remainingCount <= 0) {
            return 0;
        }
        if (batchNo > 1) {
            return remainingCount;
        }
        if (campaign.getSmartEvaluateCount() == null || campaign.getSmartEvaluateCount() <= 0) {
            return remainingCount;
        }
        return Math.min(remainingCount, campaign.getSmartEvaluateCount());
    }

    /**
     * 统计指定下标之前每个客群已承接的人数，用于恢复客群切片起点
     */
    private Map<Long, Integer> countGroupAllocatedBeforeIndex(List<EdmUmailCampaignGroupMember> orderedRecipients, int beforeIndex) {
        Map<Long, Integer> groupAllocatedMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(orderedRecipients) || beforeIndex <= 0) {
            return groupAllocatedMap;
        }
        int endIndex = Math.min(beforeIndex, orderedRecipients.size());
        for (int i = 0; i < endIndex; i++) {
            EdmUmailCampaignGroupMember member = orderedRecipients.get(i);
            if (member == null || member.getGroupId() == null) {
                continue;
            }
            groupAllocatedMap.compute(member.getGroupId(), (groupId, count) -> (count == null ? 0 : count) + 1);
        }
        return groupAllocatedMap;
    }

    /**
     * 智能优选按当前存活模板比例拆分本批次收件人，若比例异常则退化为平均分配
     */
    private Map<Long, List<EdmUmailCampaignGroupMember>> splitMembersByActiveTemplate(
            List<EdmUmailCampaignGroupMember> members,
            List<EdmUmailCampaignTemplate> activeTemplates) {
        Map<Long, List<EdmUmailCampaignGroupMember>> templateMemberMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(members) || CollUtil.isEmpty(activeTemplates)) {
            return templateMemberMap;
        }
        if (activeTemplates.size() == 1) {
            templateMemberMap.put(activeTemplates.get(0).getId(), members);
            return templateMemberMap;
        }

        int totalWeight = activeTemplates.stream()
                .map(EdmUmailCampaignTemplate::getAbSendRatio)
                .filter(Objects::nonNull)
                .filter(weight -> weight > 0)
                .mapToInt(Integer::intValue)
                .sum();
        int total = members.size();
        int startIndex = 0;
        for (int i = 0; i < activeTemplates.size(); i++) {
            EdmUmailCampaignTemplate template = activeTemplates.get(i);
            int templateCount;
            if (i == activeTemplates.size() - 1) {
                templateCount = total - startIndex;
            } else if (totalWeight > 0) {
                int weight = template.getAbSendRatio() != null && template.getAbSendRatio() > 0
                        ? template.getAbSendRatio() : 0;
                templateCount = total * weight / totalWeight;
            } else {
                templateCount = (total - startIndex) / (activeTemplates.size() - i);
            }
            int endIndex = Math.min(total, startIndex + templateCount);
            templateMemberMap.put(template.getId(), new ArrayList<>(members.subList(startIndex, endIndex)));
            startIndex = endIndex;
        }
        return templateMemberMap;
    }

    /**
     * 汇总已分配的计划发送量，用于定位下一批应承接的收件人范围
     */
    public long countAllocatedRecipients(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return 0;
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> !Objects.equals(task.getSendStatus(), -3))
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey()))
                .mapToLong(task -> task.getPlanCount() != null ? task.getPlanCount()
                        : (task.getSendCount() != null ? task.getSendCount() : 0))
                .sum();
    }

    /**
     * 判断智能优选是否已把整场活动的目标收件人全部分配进有效任务。
     */
    public boolean hasAllocatedAllRecipients(Long campaignId, List<EdmUmailCampaignTask> tasks) {
        return campaignProgressSupportService.hasAllocatedAllRecipients(campaignId, tasks);
    }

    /**
     * 获取最新一批有效任务，忽略已取消和本地已终止的任务
     */
    private List<EdmUmailCampaignTask> findLatestEffectiveBatchTasks(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return List.of();
        }
        List<EdmUmailCampaignTask> effectiveTasks = tasks.stream()
                .filter(this::isEffectiveTask)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(effectiveTasks)) {
            return List.of();
        }
        int latestBatchNo = effectiveTasks.stream()
                .map(this::resolveBatchNo)
                .max(Integer::compareTo)
                .orElse(1);
        return effectiveTasks.stream()
                .filter(task -> resolveBatchNo(task) == latestBatchNo)
                .collect(Collectors.toList());
    }

    /**
     * 判断最新批次是否已全部发送完成
     */
    private boolean isLatestBatchSendFinished(List<EdmUmailCampaignTask> latestBatchTasks) {
        if (CollUtil.isEmpty(latestBatchTasks)) {
            return false;
        }
        return latestBatchTasks.stream()
                .allMatch(task -> Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.SEND_FINISHED.getCode()));
    }

    /**
     * 判断最新批次统计是否已全部回写
     */
    private boolean isLatestBatchStatReady(List<EdmUmailCampaignTask> latestBatchTasks) {
        if (CollUtil.isEmpty(latestBatchTasks)) {
            return false;
        }
        return latestBatchTasks.stream().allMatch(task -> task.getLastSyncTime() != null);
    }

    /**
     * 判断最新批次是否已满足观察窗，避免统计刚回写就立即淘汰模板
     */
    private boolean isLatestBatchObservationWindowElapsed(List<EdmUmailCampaignTask> latestBatchTasks) {
        if (CollUtil.isEmpty(latestBatchTasks)) {
            return false;
        }
        Date latestCreateTime = latestBatchTasks.stream()
                .map(EdmUmailCampaignTask::getCreateTime)
                .filter(Objects::nonNull)
                .max(Date::compareTo)
                .orElse(null);
        if (latestCreateTime == null) {
            return false;
        }
        long observeWindowMs = TimeUnit.MINUTES.toMillis(resolveObserveWindowMinutes());
        return System.currentTimeMillis() - latestCreateTime.getTime() >= observeWindowMs;
    }

    /**
     * 当前任务是否属于智能优选推进需要关注的有效任务
     */
    private boolean isEffectiveTask(EdmUmailCampaignTask task) {
        return task != null
                && !Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.CANCELED.getCode())
                && !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey());
    }

    /**
     * 统一兼容批次号为空时按首批处理
     */
    private int resolveBatchNo(EdmUmailCampaignTask task) {
        if (task == null || task.getBatchNo() == null) {
            return 1;
        }
        return task.getBatchNo();
    }

    /**
     * 提取当前最新批次号，便于日志和后续批次编号计算
     */
    private int latestBatchNo(List<EdmUmailCampaignTask> latestBatchTasks) {
        if (CollUtil.isEmpty(latestBatchTasks)) {
            return 1;
        }
        return latestBatchTasks.stream()
                .map(this::resolveBatchNo)
                .max(Integer::compareTo)
                .orElse(1);
    }

    /**
     * 观察窗分钟数配置兜底，防止配置非法导致推进逻辑失效
     */
    private int resolveObserveWindowMinutes() {
        if (smartOptimizeObserveWindowMinutes == null || smartOptimizeObserveWindowMinutes <= 0) {
            return DEFAULT_OBSERVE_WINDOW_MINUTES;
        }
        return smartOptimizeObserveWindowMinutes;
    }

    /**
     * 首轮评估结束后，直接按评分保留最终模板数，其他模板一次性淘汰。
     */
    private void applyFinalWinningTemplates(EdmUmailCampaign campaign,
                                            List<EdmUmailCampaignTemplate> activeTemplates,
                                            List<EdmUmailCampaignTask> tasks) {
        if (campaign == null || CollUtil.isEmpty(activeTemplates)
                || campaign.getSmartKeepTemplateCount() == null
                || activeTemplates.size() <= campaign.getSmartKeepTemplateCount()) {
            return;
        }
        List<EdmUmailCampaignTemplate> rankedTemplates = rankTemplatesByPerformance(activeTemplates, tasks);
        for (int i = 0; i < rankedTemplates.size(); i++) {
            EdmUmailCampaignTemplate template = rankedTemplates.get(i);
            if (template == null || Objects.equals(template.getOptimizeStatus(), TEMPLATE_OPTIMIZE_ELIMINATED)) {
                continue;
            }
            int optimizeStatus = i < campaign.getSmartKeepTemplateCount()
                    ? TEMPLATE_OPTIMIZE_ACTIVE : TEMPLATE_OPTIMIZE_ELIMINATED;
            if (!Objects.equals(template.getOptimizeStatus(), optimizeStatus)) {
                template.setOptimizeStatus(optimizeStatus);
                campaignTemplateMapper.updateById(template);
            }
        }
    }

    /**
     * 按现有智能优选评分规则排序，越靠前表示模板表现越好。
     */
    private List<EdmUmailCampaignTemplate> rankTemplatesByPerformance(List<EdmUmailCampaignTemplate> activeTemplates,
                                                                      List<EdmUmailCampaignTask> tasks) {
        List<EdmUmailCampaignTemplate> rankedTemplates = new ArrayList<>(activeTemplates);
        rankedTemplates.sort((leftTemplate, rightTemplate) -> compareTemplatePerformance(rightTemplate, leftTemplate, tasks));
        return rankedTemplates;
    }

    /**
     * 比较模板优劣：打开率高者更优，打开率相同时点击率高者更优，再比较打开数与模板ID。
     */
    private int compareTemplatePerformance(EdmUmailCampaignTemplate leftTemplate,
                                           EdmUmailCampaignTemplate rightTemplate,
                                           List<EdmUmailCampaignTask> tasks) {
        if (leftTemplate == null && rightTemplate == null) {
            return 0;
        }
        if (leftTemplate == null) {
            return -1;
        }
        if (rightTemplate == null) {
            return 1;
        }

        int compareOpenRate = Double.compare(
                calculateTemplateOpenRate(leftTemplate.getId(), tasks),
                calculateTemplateOpenRate(rightTemplate.getId(), tasks));
        if (compareOpenRate != 0) {
            return compareOpenRate;
        }

        int compareClickRate = Double.compare(
                calculateTemplateClickRate(leftTemplate.getId(), tasks),
                calculateTemplateClickRate(rightTemplate.getId(), tasks));
        if (compareClickRate != 0) {
            return compareClickRate;
        }

        int compareOpenCount = Integer.compare(
                calculateTemplateMetric(leftTemplate.getId(), tasks, "open"),
                calculateTemplateMetric(rightTemplate.getId(), tasks, "open"));
        if (compareOpenCount != 0) {
            return compareOpenCount;
        }

        Long leftTemplateId = leftTemplate.getId() == null ? 0L : leftTemplate.getId();
        Long rightTemplateId = rightTemplate.getId() == null ? 0L : rightTemplate.getId();
        return Long.compare(leftTemplateId, rightTemplateId);
    }

    /**
     * 计算模板打开率
     */
    private double calculateTemplateOpenRate(Long templateId, List<EdmUmailCampaignTask> tasks) {
        int baseCount = calculateTemplateBaseCount(templateId, tasks);
        if (baseCount <= 0) {
            return 0D;
        }
        return (double) calculateTemplateMetric(templateId, tasks, "open") / baseCount;
    }

    /**
     * 计算模板点击率
     */
    private double calculateTemplateClickRate(Long templateId, List<EdmUmailCampaignTask> tasks) {
        int baseCount = calculateTemplateBaseCount(templateId, tasks);
        if (baseCount <= 0) {
            return 0D;
        }
        return (double) calculateTemplateMetric(templateId, tasks, "click") / baseCount;
    }

    /**
     * 计算模板统计口径分母，优先使用实际发送量，没有时回退到计划发送量
     */
    private int calculateTemplateBaseCount(Long templateId, List<EdmUmailCampaignTask> tasks) {
        int sendCount = calculateTemplateMetric(templateId, tasks, "send");
        if (sendCount > 0) {
            return sendCount;
        }
        return tasks.stream()
                .filter(task -> task != null && Objects.equals(task.getTemplateId(), templateId))
                .mapToInt(task -> task.getPlanCount() != null ? task.getPlanCount() : 0)
                .sum();
    }

    /**
     * 聚合模板维度的统计指标
     */
    private int calculateTemplateMetric(Long templateId, List<EdmUmailCampaignTask> tasks, String metricType) {
        return tasks.stream()
                .filter(task -> task != null && Objects.equals(task.getTemplateId(), templateId))
                .mapToInt(task -> {
                    if ("open".equals(metricType)) {
                        return task.getOpenCount() != null ? task.getOpenCount() : 0;
                    }
                    if ("click".equals(metricType)) {
                        return task.getClickCount() != null ? task.getClickCount() : 0;
                    }
                    return task.getSendCount() != null ? task.getSendCount() : 0;
                })
                .sum();
    }
}
