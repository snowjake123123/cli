package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.service.umail.event.EdmUmailCampaignDispatchTriggerEvent;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * UMail营销活动智能优选调度服务
 *
 * @author 杨海生
 * @since 2026-04-08
 */
@Slf4j
@Service
public class EdmUmailCampaignSmartOptimizeSchedulerService {

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignService edmUmailCampaignService;

    @Resource
    private EdmUmailCampaignAutoFinishSupportService campaignAutoFinishSupportService;

    @Resource
    private EdmUmailCampaignProgressSupportService campaignProgressSupportService;

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 扫描候选活动并推进智能优选
     */
    public void advancePendingCampaigns() {
        TenantIgnoreContext.setIgnore(true);
        try {
            List<EdmUmailCampaign> candidateCampaigns = campaignMapper.selectSmartOptimizeCandidatesWithoutTenant();
            if (CollUtil.isEmpty(candidateCampaigns)) {
                log.info("没有待推进或待收口的智能优选活动");
                return;
            }
            log.info("待推进或待收口的智能优选活动数量: {}", candidateCampaigns.size());
            for (EdmUmailCampaign candidateCampaign : candidateCampaigns) {
                if (candidateCampaign == null || candidateCampaign.getId() == null) {
                    continue;
                }
                try {
                    advanceCampaign(candidateCampaign.getId());
                } catch (Exception e) {
                    log.error("智能优选活动推进失败, campaignId={}", candidateCampaign.getId(), e);
                }
            }
        } finally {
            TenantIgnoreContext.clear();
        }
    }

    /**
     * 推进单个活动，并根据推进结果决定触发分发或结束活动
     */
    private void advanceCampaign(Long campaignId) {
        try {
            campaignProgressSupportService.refreshCampaignProgress(campaignId);
        } catch (Exception e) {
            log.error("智能优选活动刷新进度失败, campaignId={}", campaignId, e);
        }
        EdmUmailCampaignSmartOptimizeAdvanceResultEnum advanceResult =
                edmUmailCampaignService.advanceSmartOptimize(campaignId);
        if (advanceResult == EdmUmailCampaignSmartOptimizeAdvanceResultEnum.NO_ACTION) {
            return;
        }
        if (advanceResult == EdmUmailCampaignSmartOptimizeAdvanceResultEnum.WAITING_STAT_SYNC) {
            log.info("智能优选活动等待统计回写: campaignId={}", campaignId);
            return;
        }
        if (advanceResult == EdmUmailCampaignSmartOptimizeAdvanceResultEnum.WAITING_OBSERVATION_WINDOW) {
            log.info("智能优选活动等待观察窗结束: campaignId={}", campaignId);
            return;
        }
        if (advanceResult == EdmUmailCampaignSmartOptimizeAdvanceResultEnum.CREATED_NEW_TASKS) {
            applicationEventPublisher.publishEvent(new EdmUmailCampaignDispatchTriggerEvent(
                    campaignId, EdmUmailCampaignDispatchTriggerEvent.SOURCE_SMART_OPTIMIZE));
            log.info("智能优选推进完成并触发本地分发: campaignId={}", campaignId);
            return;
        }
        campaignAutoFinishSupportService.tryFinishCampaign(campaignId);
        log.info("智能优选活动进入自动收口检查: campaignId={}", campaignId);
    }
}
