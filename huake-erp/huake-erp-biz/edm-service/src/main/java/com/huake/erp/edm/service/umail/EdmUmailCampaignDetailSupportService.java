package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailAccountMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignGroupMemberMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTemplateMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignVariableConfigMapper;
import com.huake.erp.edm.dao.umail.EdmUmailDomainMapper;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailAccount;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignFinishedDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateStatItem;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * UMail营销活动详情支撑服务
 *
 * @author 杨海生
 * @since 2026-04-08
 */
@Service
public class EdmUmailCampaignDetailSupportService {

    @Resource
    private EdmUmailCampaignTemplateMapper campaignTemplateMapper;

    @Resource
    private EdmUmailCampaignVariableConfigMapper variableConfigMapper;

    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignGroupMemberMapper groupSnapshotMapper;

    @Resource
    private EdmUmailDomainMapper edmUmailDomainMapper;

    @Resource
    private EdmUmailAccountMapper edmUmailAccountMapper;

    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;

    /**
     * 查询活动模板列表
     */
    public List<EdmUmailCampaignTemplate> listCampaignTemplates(Long campaignId) {
        if (campaignId == null) {
            return Collections.emptyList();
        }
        return campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTemplate::getId)
        );
    }

    /**
     * 估算单个模板单封邮件扣减营销点数
     * 规则：每100KB扣1点，超出部分按100KB向上取整
     */
    public long estimateTemplatePointsPerEmail(EdmUmailCampaignTemplate template) {
        if (template == null || template.getContent() == null) {
            return 1L;
        }
        long contentBytes = template.getContent().getBytes(StandardCharsets.UTF_8).length;
        return Math.max((long) Math.ceil((double) contentBytes / 102400D), 1L);
    }

    /**
     * 计算预估营销点数
     */
    public long calculateEstimatedCost(List<EdmUmailCampaignTemplate> templates, long recipientCount) {
        if (recipientCount <= 0 || CollUtil.isEmpty(templates)) {
            return 0L;
        }
        return recipientCount * estimateMaxPointsPerEmail(templates);
    }

    /**
     * 回填活动返回对象中的预估营销点数
     */
    public void fillEstimatedCost(EdmUmailCampaign campaign) {
        if (campaign == null || campaign.getId() == null) {
            return;
        }
        List<EdmUmailCampaignTemplate> templates = listCampaignTemplates(campaign.getId());
        long recipientCount = countSnapshotRecipients(campaign.getId());
        campaign.setEstimatedCost(calculateEstimatedCost(templates, recipientCount));
    }

    /**
     * 统计活动快照收件人数
     */
    public long countSnapshotRecipients(Long campaignId) {
        Long recipientCount = groupSnapshotMapper.selectCount(
                new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                        .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId)
        );
        return recipientCount == null ? 0L : recipientCount;
    }

    /**
     * 组装未完成态详情，仅返回编辑/发送页回显所需数据
     */
    public void fillUnfinishedDetail(EdmUmailCampaign campaign,
                                     List<EdmUmailCampaignTemplate> templates,
                                     EdmUmailCampaignDetailResp resp) {
        if (campaign == null || resp == null) {
            return;
        }
        Long campaignId = campaign.getId();

        // 查询变量配置，供未完成页面回显模板变量
        if (CollUtil.isNotEmpty(templates)) {
            List<Long> templateIds = templates.stream()
                    .map(EdmUmailCampaignTemplate::getId)
                    .collect(Collectors.toList());
            List<EdmUmailCampaignVariableConfig> variables = variableConfigMapper.selectList(
                    new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                            .in(EdmUmailCampaignVariableConfig::getTemplateId, templateIds)
            );
            resp.setVariables(variables);
        }

        // 回显发件域名、账号及失效数据
        List<Long> domainIds = dispatchSupportService.resolveDomainIds(campaign);
        resp.setDomainIds(domainIds);
        if (CollUtil.isNotEmpty(domainIds)) {
            List<Long> existDomainIds = edmUmailDomainMapper.selectByIds(domainIds).stream()
                    .map(EdmUmailDomain::getId)
                    .collect(Collectors.toList());
            List<Long> invalidDomainIds = domainIds.stream()
                    .filter(did -> !existDomainIds.contains(did))
                    .collect(Collectors.toList());
            resp.setInvalidDomainIds(invalidDomainIds);
        }
        List<Long> accountIds = dispatchSupportService.resolveAccountIds(campaign, domainIds);
        resp.setAccountIds(accountIds);
        if (CollUtil.isNotEmpty(accountIds)) {
            List<Long> existAccountIds = edmUmailAccountMapper.selectByIds(accountIds).stream()
                    .map(EdmUmailAccount::getId)
                    .collect(Collectors.toList());
            List<Long> invalidAccountIds = accountIds.stream()
                    .filter(accountId -> !existAccountIds.contains(accountId))
                    .collect(Collectors.toList());
            resp.setInvalidAccountIds(invalidAccountIds);
        }

        long recipientCount = countSnapshotRecipients(campaignId);
        resp.setRecipientCount(recipientCount);
        resp.setEstimatedCost(calculateEstimatedCost(templates, recipientCount));
    }

    /**
     * 组装已结束活动详情，返回查看页统计与邮件内容数据
     */
    public void fillFinishedDetail(EdmUmailCampaign campaign,
                                   List<EdmUmailCampaignTemplate> templates,
                                   EdmUmailCampaignFinishedDetailResp resp) {
        Long campaignId = campaign.getId();
        if (campaignId == null || resp == null) {
            return;
        }
        long recipientCount = countSnapshotRecipients(campaignId);
        resp.setRecipientCount(recipientCount);
        resp.setEstimatedCost(calculateEstimatedCost(templates, recipientCount));

        EdmUmailCampaignStat stat = campaignStatMapper.selectOne(
                new LambdaQueryWrapper<EdmUmailCampaignStat>()
                        .eq(EdmUmailCampaignStat::getCampaignId, campaignId)
        );
        if (stat != null) {
            resp.setStat(stat);
        }

        // 查询客群信息
        if (campaign.getRecipientType().equals(1)) {
            List<String> customerGroupSet = groupSnapshotMapper.getCustomerGroupName(campaignId);
            resp.setTargetGroupName(String.join(",", customerGroupSet));
        } else {
            List<EdmUmailCampaignGroupMember> campaignGroupMembers = groupSnapshotMapper.selectList(new LambdaQueryWrapper<EdmUmailCampaignGroupMember>()
                    .eq(EdmUmailCampaignGroupMember::getCampaignId, campaignId).last("limit 2"));
            resp.setTargetGroupName(campaignGroupMembers.stream().map(EdmUmailCampaignGroupMember::getMail).collect(Collectors.joining(",")));
        }

        // 查看页邮件内容表格需要按模板顺序返回统计列表
        Map<Long, EdmUmailCampaignTemplateStatItem> templateStatsMap = buildTemplateStats(campaignId);
        resp.setTemplateStats(buildTemplateStatList(templates, templateStatsMap));
    }

    /**
     * 按模板维度聚合任务统计数据
     */
    public Map<Long, EdmUmailCampaignTemplateStatItem> buildTemplateStats(Long campaignId) {
        List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId));
        Map<Long, EdmUmailCampaignTemplateStatItem> statsMap = new HashMap<>();
        for (EdmUmailCampaignTask task : tasks) {
            if (task.getTemplateId() == null) {
                continue;
            }
            EdmUmailCampaignTemplateStatItem item = statsMap.computeIfAbsent(
                    task.getTemplateId(), this::initTemplateStatItem);
            item.setSendCount((item.getSendCount() == null ? 0 : item.getSendCount())
                    + (task.getSendCount() != null ? task.getSendCount() : 0));
            item.setSuccessCount((item.getSuccessCount() == null ? 0 : item.getSuccessCount())
                    + (task.getSuccessCount() != null ? task.getSuccessCount() : 0));
            item.setOpenCount((item.getOpenCount() == null ? 0 : item.getOpenCount())
                    + (task.getOpenCount() != null ? task.getOpenCount() : 0));
            item.setClickCount((item.getClickCount() == null ? 0 : item.getClickCount())
                    + (task.getClickCount() != null ? task.getClickCount() : 0));
            item.setUnsubCount((item.getUnsubCount() == null ? 0 : item.getUnsubCount())
                    + (task.getUnsubCount() != null ? task.getUnsubCount() : 0));
        }
        return statsMap;
    }

    /**
     * 按活动模板顺序组装模板统计列表
     */
    public List<EdmUmailCampaignTemplateStatItem> buildTemplateStatList(
            List<EdmUmailCampaignTemplate> templates,
            Map<Long, EdmUmailCampaignTemplateStatItem> statsMap) {
        if (CollUtil.isEmpty(templates)) {
            return Collections.emptyList();
        }
        List<EdmUmailCampaignTemplateStatItem> statList = new ArrayList<>(templates.size());
        for (EdmUmailCampaignTemplate template : templates) {
            if (template == null || template.getId() == null) {
                continue;
            }
            statList.add(buildTemplateStatListItem(template, statsMap.get(template.getId())));
        }
        return statList;
    }

    /**
     * 查询模板邮件详情（查看页面点击邮件主题弹窗）
     */
    public BaseResult<EdmUmailCampaignTemplateDetailResp> getTemplateDetail(Long campaignId, Long templateId) {
        EdmUmailCampaignTemplate template = campaignTemplateMapper.selectOne(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .eq(EdmUmailCampaignTemplate::getId, templateId));
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
        }

        EdmUmailCampaignTemplateDetailResp resp = new EdmUmailCampaignTemplateDetailResp();
        resp.setSubject(template.getSubject());
        resp.setName(template.getName());
        resp.setContent(template.getContent());
        resp.setAbSendRatio(template.getAbSendRatio());
        resp.setSenderName(template.getSenderName());
        resp.setReplyAddress(template.getReplyAddress());

        EdmUmailCampaignTemplateStatItem statItem = buildTemplateStats(campaignId).get(templateId);
        if (statItem != null) {
            resp.setSendCount(statItem.getSendCount());
            resp.setSuccessCount(statItem.getSuccessCount());
            resp.setOpenCount(statItem.getOpenCount());
            resp.setClickCount(statItem.getClickCount());
            resp.setUnsubCount(statItem.getUnsubCount());
        }
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 查询活动模板详情，供编辑页模板回显
     */
    public BaseResult<EdmUmailCampaignTemplateResp> getCampaignTemplateDetail(Long campaignId, Long templateId) {
        EdmUmailCampaignTemplate template = campaignTemplateMapper.selectOne(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .eq(EdmUmailCampaignTemplate::getId, templateId));
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_RECORD_INVALID);
        }

        EdmUmailCampaignTemplateResp resp = new EdmUmailCampaignTemplateResp();
        resp.setSubject(template.getSubject());
        resp.setName(template.getName());
        resp.setContent(template.getContent());
        resp.setSenderName(template.getSenderName());
        resp.setReplyAddress(template.getReplyAddress());

        List<EdmUmailCampaignVariableConfig> variables = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getTemplateId()));
        if (CollUtil.isNotEmpty(variables)) {
            resp.setVariables(variables);
        }
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 估算单封邮件最大扣减营销点数
     * 规则：每100KB扣1点，超出部分按100KB向上取整
     */
    private long estimateMaxPointsPerEmail(List<EdmUmailCampaignTemplate> templates) {
        long maxPointsPerEmail = 0L;
        for (EdmUmailCampaignTemplate template : templates) {
            maxPointsPerEmail = Math.max(maxPointsPerEmail, estimateTemplatePointsPerEmail(template));
        }
        return Math.max(maxPointsPerEmail, 1L);
    }

    /**
     * 初始化模板统计项，避免详情页缺少空统计行
     */
    private EdmUmailCampaignTemplateStatItem initTemplateStatItem(Long templateId) {
        EdmUmailCampaignTemplateStatItem item = new EdmUmailCampaignTemplateStatItem();
        item.setTemplateId(templateId);
        item.setSendCount(0);
        item.setSuccessCount(0);
        item.setOpenCount(0);
        item.setClickCount(0);
        item.setUnsubCount(0);
        return item;
    }

    /**
     * 组装邮件内容表格行，合并模板基础信息与统计数据
     */
    private EdmUmailCampaignTemplateStatItem buildTemplateStatListItem(EdmUmailCampaignTemplate template,
                                                                       EdmUmailCampaignTemplateStatItem statItem) {
        EdmUmailCampaignTemplateStatItem item = initTemplateStatItem(template.getId());
        item.setSubject(template.getSubject());
        item.setSenderName(template.getSenderName());
        item.setReplyAddress(template.getReplyAddress());
        item.setAbSendRatio(template.getAbSendRatio());
        if (statItem == null) {
            return item;
        }
        item.setSendCount(statItem.getSendCount());
        item.setSuccessCount(statItem.getSuccessCount());
        item.setOpenCount(statItem.getOpenCount());
        item.setClickCount(statItem.getClickCount());
        item.setUnsubCount(statItem.getUnsubCount());
        return item;
    }
}
