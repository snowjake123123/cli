package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailYesNoEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * UMail活动进度支撑服务
 *
 * @author 杨海生
 * @since 2026-04-15
 */
@Service
public class EdmUmailCampaignProgressSupportService {

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;

    @Resource
    private EdmUmailCampaignRecipientSupportService recipientSupportService;

    /**
     * 按普通活动同口径刷新活动进度，供智能优选定时和统计同步复用。
     */
    public void refreshCampaignProgress(Long campaignId) {
        if (campaignId == null) {
            return;
        }
        EdmUmailCampaign campaign = campaignMapper.selectListWithoutTenant(
                        new LambdaQueryWrapper<EdmUmailCampaign>()
                                .eq(EdmUmailCampaign::getId, campaignId)
                                .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
        if (campaign == null) {
            return;
        }
        List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectListWithoutTenant(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId));
        refreshCampaignProgress(campaign, tasks);
    }

    /**
     * 已知活动和任务集合时刷新进度，避免重复查库。
     */
    public void refreshCampaignProgress(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks) {
        if (campaign == null || campaign.getId() == null) {
            return;
        }
        EdmUmailCampaignStat stat = campaignStatMapper.getByIdWithoutTenant(campaign.getId());
        Date now = new Date();
        if (stat == null) {
            stat = buildEmptyStat(campaign, now);
        }
        stat.setProgress(resolveProgress(campaign, tasks));
        stat.setStatTime(now);
        campaignStatMapper.insertOrUpdateWithoutTenant(stat);
    }

    /**
     * 统一计算活动进度，严格复用普通活动当前整数截断口径。
     */
    public int resolveProgress(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks) {
        if (canForceProgress100(campaign, tasks)) {
            return 100;
        }
        int planCount = campaign == null || campaign.getPlanCount() == null ? 0 : campaign.getPlanCount();
        if (planCount <= 0) {
            return 0;
        }
        long progressRecipientCount = countProgressRecipients(tasks);
        return (int) Math.min(100L, progressRecipientCount * 100 / planCount);
    }

    /**
     * 判断当前活动是否允许按普通活动规则直接修正到100%。
     */
    public boolean canForceProgress100(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks) {
        if (campaign == null || CollUtil.isEmpty(tasks)) {
            return false;
        }
        if (!isAllEffectiveTasksSendFinished(tasks)) {
            return false;
        }
        if (!isAllEffectiveRemoteTaskStatReady(tasks)) {
            return false;
        }
        if (!EdmUmailYesNoEnum.isYes(campaign.getSmartOptimizeEnabled())) {
            return true;
        }
        return hasAllocatedAllRecipients(campaign.getId(), tasks);
    }

    /**
     * 活动自动结束与进度100保持同口径，避免出现进度未100但活动先结束。
     */
    public boolean canFinishCampaign(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> tasks) {
        return canForceProgress100(campaign, tasks);
    }

    /**
     * 判断所有有效任务是否都已发送完成。
     */
    public boolean isAllEffectiveTasksSendFinished(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return false;
        }
        return tasks.stream()
                .filter(this::isEffectiveTask)
                .allMatch(task -> Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.SEND_FINISHED.getCode()));
    }

    /**
     * 判断所有有效远端任务的统计是否都已回写。
     */
    public boolean isAllEffectiveRemoteTaskStatReady(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return true;
        }
        return tasks.stream()
                .filter(this::isEffectiveTask)
                .filter(task -> task.getUmailTaskId() != null)
                .allMatch(task -> task.getLastSyncTime() != null);
    }

    /**
     * 统计当前已进入有效任务的真实收件人数。
     */
    public long countProgressRecipients(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return 0L;
        }
        return tasks.stream()
                .filter(Objects::nonNull)
                .filter(task -> !Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.CANCELED.getCode()))
                .filter(task -> !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey()))
                .mapToLong(task -> task.getRealRecipientCount() != null ? task.getRealRecipientCount() : 0L)
                .sum();
    }

    /**
     * 汇总已分配的计划发送量，用于判断整场活动是否已经全部推进完成。
     */
    public long countAllocatedRecipients(List<EdmUmailCampaignTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return 0L;
        }
        return tasks.stream()
                .filter(this::isEffectiveTask)
                .mapToLong(task -> task.getPlanCount() != null ? task.getPlanCount()
                        : (task.getSendCount() != null ? task.getSendCount() : 0))
                .sum();
    }

    /**
     * 判断智能优选是否已把整场活动目标收件人全部分配进有效任务。
     */
    public boolean hasAllocatedAllRecipients(Long campaignId, List<EdmUmailCampaignTask> tasks) {
        if (campaignId == null) {
            return false;
        }
        long targetRecipientCount = recipientSupportService.countTargetRecipients(campaignId);
        if (targetRecipientCount <= 0) {
            return false;
        }
        return countAllocatedRecipients(tasks) >= targetRecipientCount;
    }

    /**
     * 当前任务是否属于进度与收口判断需要关注的有效任务。
     */
    private boolean isEffectiveTask(EdmUmailCampaignTask task) {
        return task != null
                && !Objects.equals(task.getSendStatus(), EdmUmailSendStatusEnum.CANCELED.getCode())
                && !Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.STOPPED.getKey());
    }

    /**
     * 初始化空统计对象，避免首次写入时页面拿到空值。
     */
    private EdmUmailCampaignStat buildEmptyStat(EdmUmailCampaign campaign, Date now) {
        EdmUmailCampaignStat stat = new EdmUmailCampaignStat();
        stat.setCampaignId(campaign.getId());
        stat.setCreateTime(now);
        stat.setTenantId(campaign.getTenantId());
        stat.setSendCount(0);
        stat.setSuccessCount(0);
        stat.setSuccessRate(BigDecimal.ZERO);
        stat.setOpenCount(0);
        stat.setOpenRate(BigDecimal.ZERO);
        stat.setClickCount(0);
        stat.setClickRate(BigDecimal.ZERO);
        stat.setUnsubCount(0);
        stat.setUnsubRate(BigDecimal.ZERO);
        stat.setInvalidCount(0);
        stat.setComplainCount(0);
        stat.setErrorCount(0);
        stat.setProgress(0);
        stat.setStatTime(now);
        return stat;
    }
}
