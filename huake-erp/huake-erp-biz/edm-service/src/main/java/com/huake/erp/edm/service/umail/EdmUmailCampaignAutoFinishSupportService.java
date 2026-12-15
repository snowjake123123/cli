package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * UMail活动自动结束支撑服务
 *
 * @author 杨海生
 * @since 2026-04-09
 */
@Service
public class EdmUmailCampaignAutoFinishSupportService {

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;

    @Resource
    private EdmUmailCampaignProgressSupportService campaignProgressSupportService;

    @Resource
    private EdmUmailCampaignBillingSupportService billingSupportService;

    /**
     * 尝试自动结束活动。
     * 统一要求无本地待处理任务、无远端在途任务，且满足进度收口口径后才允许结束。
     */
    public void tryFinishCampaign(Long campaignId) {
        if (campaignId == null) {
            return;
        }
        EdmUmailCampaign latestCampaign = campaignMapper.selectById(campaignId);
        if (latestCampaign == null
                || !Objects.equals(latestCampaign.getStatus(), EdmUmailCampaignStatusEnum.SENDING.getKey())) {
            return;
        }

        List<EdmUmailCampaignTask> allTasks = campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId));
        if (CollUtil.isEmpty(allTasks)) {
            return;
        }
        if (allTasks.stream().anyMatch(this::hasPendingLocalTask)) {
            return;
        }
        if (allTasks.stream().anyMatch(this::hasActiveRemoteTask)) {
            return;
        }
        if (!campaignProgressSupportService.canFinishCampaign(latestCampaign, allTasks)) {
            return;
        }

        int updateCount = campaignMapper.updateFinishWithoutTenant(campaignId);
        if (updateCount > 0) {
            markCampaignStatFinished(campaignId, latestCampaign);
            billingSupportService.settleCampaignBilling(campaignId);
        }
    }

    /**
     * 活动真正结束时，统一将进度修正为100，避免最后一次收口不是由统计同步触发时出现状态已结束但进度未满。
     */
    private void markCampaignStatFinished(Long campaignId, EdmUmailCampaign campaign) {
        EdmUmailCampaignStat stat = campaignStatMapper.getByIdWithoutTenant(campaignId);
        Date now = new Date();
        if (stat == null) {
            stat = new EdmUmailCampaignStat();
            stat.setCampaignId(campaignId);
            stat.setCreateTime(now);
            if (campaign != null && campaign.getTenantId() != null) {
                stat.setTenantId(campaign.getTenantId());
            }
        }
        stat.setProgress(100);
        stat.setStatTime(now);
        campaignStatMapper.insertOrUpdateWithoutTenant(stat);
    }

    /**
     * 判断是否还有待本地调度的任务
     */
    private boolean hasPendingLocalTask(EdmUmailCampaignTask task) {
        if (task == null) {
            return false;
        }
        return Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey())
                || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PROCESSING.getKey())
                || Objects.equals(task.getLocalStatus(), EdmUmailCampaignTaskLocalStatusEnum.PAUSED.getKey());
    }

    /**
     * 判断是否仍存在未终态的UMail任务
     */
    private boolean hasActiveRemoteTask(EdmUmailCampaignTask task) {
        return task != null
                && task.getUmailTaskId() != null
                && !isTerminalTaskSendStatus(task.getSendStatus());
    }

    /**
     * UMail任务终态判断
     */
    private boolean isTerminalTaskSendStatus(Integer sendStatus) {
        return Objects.equals(sendStatus, EdmUmailSendStatusEnum.SEND_FINISHED.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.TASK_STOPPED.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.CANCELED.getCode())
                || Objects.equals(sendStatus, EdmUmailSendStatusEnum.SEND_ERROR.getCode());
    }
}
