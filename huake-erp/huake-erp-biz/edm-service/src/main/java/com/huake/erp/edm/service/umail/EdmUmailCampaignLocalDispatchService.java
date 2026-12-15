package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTemplateMapper;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignDispatchResultEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskBillingStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import com.huake.erp.model.system.vo.TenantEmailMarketingQuotaOperateContext;
import com.huake.erp.system.service.TenantEmailMarketingQuotaService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/**
 * UMail活动本地任务分发服务
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Slf4j
@Service
public class EdmUmailCampaignLocalDispatchService {

    private static final int MANUAL_TRIGGER_LIMIT = 1;
    private static final int DEFAULT_EXCEPTION_RETRY_LIMIT = 3;
    private static final int MAX_DISPATCH_ERROR_MSG_LENGTH = 500;
    private static final String QUOTA_INSUFFICIENT_ERROR_MSG = "营销点数不足，任务已暂停";
    private static final int TASK_QUOTA_READY = 1;
    private static final int TASK_QUOTA_INSUFFICIENT = 2;
    private static final int TASK_QUOTA_RETRY_LATER = 3;

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignTemplateMapper campaignTemplateMapper;

    @Resource
    private EdmUmailCampaignGroupMemberMapper groupSnapshotMapper;

    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;

    @Resource
    private EdmUmailCampaignRecipientSupportService recipientSupportService;

    @Resource
    private TenantEmailMarketingQuotaService tenantEmailMarketingQuotaService;

    @Resource
    private EdmUmailCampaignService campaignService;

    @Resource
    private EdmUmailTaskRateLimitService taskRateLimitService;

    @Resource
    private EdmUmailCampaignOperateLockSupportService campaignOperateLockSupportService;

    @Value("${umail.dispatch.exception-retry-limit:3}")
    private Integer exceptionRetryLimit;

    /**
     * 手动触发一次活动本地任务分发，避免活动启动/恢复后完全依赖定时任务
     */
    public void triggerCampaignDispatch(Long campaignId) {
        if (campaignId == null) {
            return;
        }
        EdmUmailCampaign campaign = campaignMapper.selectById(campaignId);
        dispatchCampaignInternal(campaign, MANUAL_TRIGGER_LIMIT);
    }

    /**
     * 定时任务按轮询方式扫描发送中的活动，每轮每个活动最多创建一个UMail任务
     */
    public void dispatchPendingTasks() {
        TenantIgnoreContext.setIgnore(true);
        try {
            while (true) {
                List<EdmUmailCampaign> campaigns = campaignMapper.selectDispatchCandidatesWithoutTenant();
                if (CollUtil.isEmpty(campaigns)) {
                    return;
                }
                boolean dispatchedAny = false;
                for (EdmUmailCampaign campaign : campaigns) {
                    EdmUmailCampaignDispatchResultEnum dispatchResult =
                            dispatchCampaignInternal(campaign, MANUAL_TRIGGER_LIMIT);
                    if (Objects.equals(dispatchResult, EdmUmailCampaignDispatchResultEnum.DISPATCHED)) {
                        dispatchedAny = true;
                        continue;
                    }
                    if (Objects.equals(dispatchResult, EdmUmailCampaignDispatchResultEnum.RATE_LIMIT_EXHAUSTED)) {
                        return;
                    }
                }
                if (!dispatchedAny) {
                    return;
                }
            }
        } finally {
            TenantIgnoreContext.clear();
        }
    }

    /**
     * 推进单个活动的本地任务
     */
    private EdmUmailCampaignDispatchResultEnum dispatchCampaignInternal(EdmUmailCampaign campaign, Integer maxTasks) {
        if (campaign == null || !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
            return EdmUmailCampaignDispatchResultEnum.SKIPPED;
        }
        if (!isDispatchTimeReached(campaign)) {
            return EdmUmailCampaignDispatchResultEnum.SKIPPED;
        }
        BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = dispatchSupportService.buildSendTaskParamForDispatch(campaign);
        if (!sendTaskParamResult.isSuccess()) {
            log.warn("本地任务分发跳过，发件参数校验未通过: campaignId={}, code={}",
                    campaign.getId(), sendTaskParamResult.getCode());
            return EdmUmailCampaignDispatchResultEnum.SKIPPED;
        }

        List<EdmUmailCampaignTask> pendingTasks = campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaign.getId())
                        .in(EdmUmailCampaignTask::getLocalStatus,
                                EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey(),
                                EdmUmailCampaignTaskLocalStatusEnum.PROCESSING.getKey())
                        .orderByAsc(EdmUmailCampaignTask::getBatchNo, EdmUmailCampaignTask::getId));
        if (CollUtil.isEmpty(pendingTasks)) {
            return EdmUmailCampaignDispatchResultEnum.NO_PENDING_TASK;
        }

        List<EdmUmailCampaignGroupMember> allSnapshots = groupSnapshotMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaign.getId())
                        .orderByAsc(EdmUmailCampaignGroupMember::getId));
        LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap =
                recipientSupportService.buildOrderedGroupMemberMap(allSnapshots);
        List<EdmUmailCampaignGroupMember> orderedRecipients =
                recipientSupportService.distinctMembersByMail(allSnapshots);

        int processedCount = 0;
        EdmUmailCampaignDispatchResultEnum finalResult = EdmUmailCampaignDispatchResultEnum.SKIPPED;
        for (EdmUmailCampaignTask task : pendingTasks) {
            if (maxTasks != null && processedCount >= maxTasks) {
                break;
            }
            try {
                EdmUmailCampaignDispatchResultEnum dispatchResult = processTask(
                        campaign, task, sendTaskParamResult.getData(), orderedRecipients, orderedGroupMemberMap);
                if (Objects.equals(dispatchResult, EdmUmailCampaignDispatchResultEnum.RATE_LIMIT_EXHAUSTED)) {
                    finalResult = EdmUmailCampaignDispatchResultEnum.RATE_LIMIT_EXHAUSTED;
                    break;
                }
                if (Objects.equals(dispatchResult, EdmUmailCampaignDispatchResultEnum.DISPATCHED)) {
                    finalResult = EdmUmailCampaignDispatchResultEnum.DISPATCHED;
                }
            } catch (Exception e) {
                log.error("本地任务分发失败: campaignId={}, taskId={}", campaign.getId(), task.getId(), e);
                if (handleTaskDispatchException(campaign, task, e)) {
                    break;
                }
            }
            processedCount++;
        }
        return finalResult;
    }

    /**
     * 单条任务推进本地名单上传、模板上传、建任务
     */
    private EdmUmailCampaignDispatchResultEnum processTask(EdmUmailCampaign campaign, EdmUmailCampaignTask task,
                                                           EdmUmailSendTaskParam sendTaskParam,
                                                           List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                           LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap) {
        if (!switchTaskToProcessing(task)) {
            return EdmUmailCampaignDispatchResultEnum.SKIPPED;
        }
        boolean remoteTaskCreateStarted = false;
        String permitToken = null;
        try {
            if (!ensureCampaignSending(task.getCampaignId(), task)) {
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            EdmUmailCampaignTemplate template = campaignTemplateMapper.selectById(task.getTemplateId());
            if (template == null) {
                markTaskStopped(task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            List<EdmUmailCampaignGroupMember> members = resolveTaskMembers(task, orderedRecipients, orderedGroupMemberMap);
            if (CollUtil.isEmpty(members)) {
                finishEmptyTask(campaign, task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (task.getUmailListId() == null) {
                dispatchSupportService.prepareLocalTaskMailList(campaign, template, task, members);
                updateTask(task);
            }
            if (!ensureCampaignSending(task.getCampaignId(), task)) {
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (task.getRealRecipientCount() != null && task.getRealRecipientCount() <= 0) {
                finishEmptyTask(campaign, task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (task.getUmailTplId() == null) {
                dispatchSupportService.prepareLocalTaskTemplate(campaign, template, task);
                updateTask(task);
            }
            if (!ensureCampaignSending(task.getCampaignId(), task)) {
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (task.getUmailTaskId() != null) {
                task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
                updateTask(task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }

            EdmUmailTaskRateLimitResult rateLimitResult = taskRateLimitService.tryAcquirePermit();
            if (!rateLimitResult.isAcquired()) {
                resetTaskToWaiting(task);
                if (rateLimitResult.isRateLimitExhausted()) {
                    return EdmUmailCampaignDispatchResultEnum.RATE_LIMIT_EXHAUSTED;
                }
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            permitToken = rateLimitResult.getPermitToken();

            int quotaFreezeResult = ensureTaskQuotaFrozen(campaign, task);
            if (quotaFreezeResult == TASK_QUOTA_INSUFFICIENT) {
                taskRateLimitService.releasePermit(permitToken);
                handleTaskQuotaInsufficient(campaign, task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (quotaFreezeResult == TASK_QUOTA_RETRY_LATER) {
                taskRateLimitService.releasePermit(permitToken);
                resetTaskToWaiting(task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            if (!ensureCampaignSending(task.getCampaignId(), task)) {
                taskRateLimitService.releasePermit(permitToken);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            RLock dispatchLock = campaignOperateLockSupportService.tryLockForDispatch(task.getCampaignId());
            if (dispatchLock == null) {
                log.info("UMail建任务跳过，活动操作锁未获取到，等待下一轮重试: campaignId={}, taskId={}",
                        campaign.getId(), task.getId());
                taskRateLimitService.releasePermit(permitToken);
                resetTaskToWaiting(task);
                return EdmUmailCampaignDispatchResultEnum.SKIPPED;
            }
            try {
                EdmUmailCampaignTask latestTask = campaignTaskMapper.selectById(task.getId());
                if (latestTask == null) {
                    taskRateLimitService.releasePermit(permitToken);
                    return EdmUmailCampaignDispatchResultEnum.SKIPPED;
                }
                task = latestTask;
                if (!ensureCampaignSending(task.getCampaignId(), task)) {
                    taskRateLimitService.releasePermit(permitToken);
                    return EdmUmailCampaignDispatchResultEnum.SKIPPED;
                }
                if (task.getUmailTaskId() != null
                        || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey())
                        || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey())) {
                    if (task.getUmailTaskId() != null) {
                        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
                        updateTask(task);
                    }
                    taskRateLimitService.releasePermit(permitToken);
                    return EdmUmailCampaignDispatchResultEnum.SKIPPED;
                }

                if (dispatchSupportService.tryBindExistingUmailTaskBeforeRetry(campaign, task)) {
                    clearDispatchExceptionInfo(task);
                    updateTask(task);
                    updateCampaignLastDispatchTime(campaign.getId(), task.getId(), task.getUmailTaskId());
                    taskRateLimitService.releasePermit(permitToken);
                    return EdmUmailCampaignDispatchResultEnum.DISPATCHED;
                }

                remoteTaskCreateStarted = true;
                // 同一把活动锁内再次确认状态后才允许真正创建远端任务，
                // 避免暂停/结束与建任务并发穿透。
                dispatchSupportService.createUmailTaskFromLocalTask(
                        campaign, template, task, sendTaskParam, EdmUmailSendStatusEnum.SENDING.getCode(), null);
                clearDispatchExceptionInfo(task);
                updateTask(task);
                updateCampaignLastDispatchTime(campaign.getId(), task.getId(), task.getUmailTaskId());
                log.info("UMail建任务额度占用成功: campaignId={}, taskId={}, umailTaskId={}",
                        campaign.getId(), task.getId(), task.getUmailTaskId());
                return EdmUmailCampaignDispatchResultEnum.DISPATCHED;
            } finally {
                campaignOperateLockSupportService.unlockQuietly(dispatchLock);
            }
        } catch (Exception e) {
            if (permitToken != null && !remoteTaskCreateStarted) {
                taskRateLimitService.releasePermit(permitToken);
            }
            throw e;
        }
    }

    /**
     * 将任务置为处理中，避免同一轮被重复推进
     */
    private boolean switchTaskToProcessing(EdmUmailCampaignTask task) {
        if (task == null || task.getId() == null) {
            return false;
        }
        if (Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey())
                || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey())
                || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey())) {
            return false;
        }
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.PROCESSING.getKey());
        updateTask(task);
        return true;
    }

    /**
     * 每个关键步骤前重新校验活动状态，确保暂停后立即拦截后续上传/建任务
     */
    private boolean ensureCampaignSending(Long campaignId, EdmUmailCampaignTask task) {
        EdmUmailCampaign latestCampaign = campaignMapper.selectById(campaignId);
        if (latestCampaign == null) {
            markTaskStopped(task);
            return false;
        }
        if (Objects.equals(latestCampaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
            return true;
        }
        if (Objects.equals(latestCampaign.getStatus(), EdmUmailCampaignStatusEnum.PAUSED.getKey())) {
            task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey());
        } else {
            task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey());
        }
        updateTask(task);
        return false;
    }

    /**
     * 解析任务对应的收件人切片
     */
    private List<EdmUmailCampaignGroupMember> resolveTaskMembers(EdmUmailCampaignTask task,
                                                                 List<EdmUmailCampaignGroupMember> orderedRecipients,
                                                                 LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap) {
        List<EdmUmailCampaignGroupMember> sourceMembers;
        if (task.getGroupId() == null) {
            sourceMembers = orderedRecipients;
        } else {
            sourceMembers = orderedGroupMemberMap.get(task.getGroupId());
        }
        if (CollUtil.isEmpty(sourceMembers)
                || task.getMemberStartIndex() == null
                || task.getMemberEndIndex() == null) {
            return Collections.emptyList();
        }
        int startIndex = Math.max(0, task.getMemberStartIndex());
        int endIndex = Math.min(sourceMembers.size(), task.getMemberEndIndex());
        if (startIndex >= endIndex) {
            return Collections.emptyList();
        }
        return new ArrayList<>(sourceMembers.subList(startIndex, endIndex));
    }

    /**
     * 标记没有有效收件人的本地任务为完成，避免继续创建远端任务
     */
    private void finishEmptyTask(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        dispatchSupportService.cleanupRemoteResources(task.getUmailListId(), task.getUmailTplId());
        if (dispatchSupportService.isTaskQuotaFrozen(task)) {
            dispatchSupportService.releaseFrozenLocalTaskQuota(campaign, Collections.singletonList(task));
        }
        task.setUmailListId(null);
        task.setUmailTplId(null);
        task.setReservedCost(0L);
        task.setSendStatus(EdmUmailSendStatusEnum.SEND_FINISHED.getCode());
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
        task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.SETTLED.getKey());
        task.setBillingTime(new Date());
        updateTask(task);
    }

    /**
     * 新链路任务在启动前已完成冻结，这里仅为历史存量任务保留一次兜底冻结
     */
    private int ensureTaskQuotaFrozen(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        if (dispatchSupportService.isTaskQuotaFrozen(task)) {
            return TASK_QUOTA_READY;
        }
        if (task.getReservedCost() == null || task.getReservedCost() <= 0) {
            return TASK_QUOTA_READY;
        }
        Long currentQuota = tenantEmailMarketingQuotaService.getCurrentQuota(campaign.getTenantId());
        if (currentQuota == null || task.getReservedCost() > currentQuota) {
            return TASK_QUOTA_INSUFFICIENT;
        }
        boolean frozen = tenantEmailMarketingQuotaService.freezeCount(
                buildQuotaOperateContext(campaign), task.getReservedCost(), buildTaskQuotaRemark(campaign, task));
        if (!frozen) {
            return TASK_QUOTA_RETRY_LATER;
        }
        task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.FROZEN.getKey());
        updateTask(task);
        return TASK_QUOTA_READY;
    }

    /**
     * 点数不足不再回到 waiting，直接标记并触发系统暂停，避免无限重试
     */
    private void handleTaskQuotaInsufficient(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        if (campaign == null || task == null || task.getId() == null) {
            return;
        }
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey());
        task.setDispatchErrorMsg(QUOTA_INSUFFICIENT_ERROR_MSG);
        updateTask(task);
        BaseResult<Void> pauseResult = campaignService.pauseCampaignBySystem(campaign.getId());
        if (!pauseResult.isSuccess()) {
            log.error("任务冻结点数不足后自动暂停活动失败: campaignId={}, taskId={}, code={}",
                    campaign.getId(), task.getId(), pauseResult.getCode());
        }
    }

    /**
     * 仅真正抛出的异常才累计次数，达到上限后自动暂停活动，避免本地任务无限重试
     */
    private boolean handleTaskDispatchException(EdmUmailCampaign campaign, EdmUmailCampaignTask task, Exception e) {
        if (campaign == null || task == null || task.getId() == null) {
            return false;
        }
        int currentExceptionCount = recordTaskDispatchException(task, e);
        int retryLimit = resolveExceptionRetryLimit();
        if (currentExceptionCount < retryLimit) {
            resetTaskToWaiting(task);
            return false;
        }
        BaseResult<Void> pauseResult = campaignService.pauseCampaignBySystem(campaign.getId());
        if (pauseResult.isSuccess()) {
            log.warn("本地任务分发异常次数达到上限，系统自动暂停活动: campaignId={}, taskId={}, exceptionCount={}, retryLimit={}",
                    campaign.getId(), task.getId(), currentExceptionCount, retryLimit);
            return true;
        }
        log.error("本地任务分发异常次数达到上限后自动暂停活动失败: campaignId={}, taskId={}, exceptionCount={}, retryLimit={}, code={}",
                campaign.getId(), task.getId(), currentExceptionCount, retryLimit, pauseResult.getCode());
        resetTaskToWaiting(task);
        return false;
    }

    /**
     * 记录最近一次分发异常，便于下次调度判断是否继续重试
     */
    private int recordTaskDispatchException(EdmUmailCampaignTask task, Exception e) {
        if (task == null || task.getId() == null) {
            return 0;
        }
        int currentExceptionCount = task.getDispatchExceptionCount() == null ? 0 : task.getDispatchExceptionCount();
        currentExceptionCount++;
        String dispatchErrorMsg = buildDispatchExceptionMsg(e);
        Date updateTime = new Date();
        task.setDispatchExceptionCount(currentExceptionCount);
        task.setDispatchErrorMsg(dispatchErrorMsg);
        task.setUpdateTime(updateTime);
        campaignTaskMapper.recordDispatchException(task.getId(), currentExceptionCount, dispatchErrorMsg, updateTime);
        return currentExceptionCount;
    }

    /**
     * 配置缺失或误配时回落默认值，避免再次出现无限重试
     */
    private int resolveExceptionRetryLimit() {
        if (exceptionRetryLimit == null || exceptionRetryLimit <= 0) {
            return DEFAULT_EXCEPTION_RETRY_LIMIT;
        }
        return exceptionRetryLimit;
    }

    /**
     * 单条任务创建远端任务成功后清空历史异常痕迹
     */
    private void clearDispatchExceptionInfo(EdmUmailCampaignTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        Date updateTime = new Date();
        task.setDispatchExceptionCount(0);
        task.setDispatchErrorMsg(null);
        task.setUpdateTime(updateTime);
        campaignTaskMapper.clearDispatchExceptionInfo(task.getId(), updateTime);
    }

    /**
     * 异常信息仅保留关键摘要，避免占满字段长度
     */
    private String buildDispatchExceptionMsg(Exception e) {
        if (e == null) {
            return null;
        }
        String errorMsg = StrUtil.trim(e.getMessage());
        if (StrUtil.isBlank(errorMsg)) {
            errorMsg = e.getClass().getSimpleName();
        } else if (!(errorMsg.startsWith(e.getClass().getSimpleName() + ":"))) {
            errorMsg = e.getClass().getSimpleName() + ": " + errorMsg;
        }
        return StrUtil.sub(errorMsg, 0, MAX_DISPATCH_ERROR_MSG_LENGTH);
    }

    /**
     * 本地未终态任务失败后改回待处理，保留已上传资源用于后续续跑
     */
    private void resetTaskToWaiting(EdmUmailCampaignTask task) {
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey());
        updateTask(task);
    }

    /**
     * 任务或活动不存在时直接终止本地继续推进
     */
    private void markTaskStopped(EdmUmailCampaignTask task) {
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey());
        updateTask(task);
    }

    /**
     * 统一落库本地任务状态
     */
    private void updateTask(EdmUmailCampaignTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        task.setUpdateTime(new Date());
        campaignTaskMapper.updateById(task);
    }

    /**
     * 记录最近一次成功创建远端任务的时间，供下一轮公平排序使用
     */
    private void updateCampaignLastDispatchTime(Long campaignId, Long taskId, Long umailTaskId) {
        if (campaignId == null || taskId == null || umailTaskId == null) {
            return;
        }
        EdmUmailCampaign updateCampaign = new EdmUmailCampaign();
        Date now = new Date();
        updateCampaign.setId(campaignId);
        updateCampaign.setLastDispatchTaskTime(now);
        updateCampaign.setUpdateTime(now);
        campaignMapper.updateById(updateCampaign);
    }

    /**
     * 判断当前是否已到本地创建远端任务的时间
     */
    private boolean isDispatchTimeReached(EdmUmailCampaign campaign) {
        Date sendTime = dispatchSupportService.resolveTaskSendTime(campaign);
        return sendTime == null || !sendTime.after(new Date());
    }

    /**
     * 任务冻结备注与结算保持一致，便于对账
     */
    private String buildTaskQuotaRemark(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        return dispatchSupportService.buildTaskQuotaRemark(campaign, task.getId());
    }

    /**
     * 异步/定时发送链路统一记为系统操作，并保留活动机构维度
     */
    private TenantEmailMarketingQuotaOperateContext buildQuotaOperateContext(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return null;
        }
        return TenantEmailMarketingQuotaOperateContext.system(campaign.getTenantId(), campaign.getOrgId(), campaign.getName());
    }

}
