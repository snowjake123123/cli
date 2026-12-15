package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCustomerGroupStatMapper;
import com.huake.erp.edm.utils.PercentUtils;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignStat;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupStat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UMail统计同步服务
 * 封装活动/客群统计同步逻辑，供xxl-job定时任务调用
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Service
public class EdmUmailStatSyncService {

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;

    @Resource
    private EdmUmailCustomerGroupStatMapper groupStatMapper;

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private EdmUmailCampaignBillingSupportService billingSupportService;

    @Resource
    private EdmUmailCampaignAutoFinishSupportService campaignAutoFinishSupportService;

    @Resource
    private EdmUmailCampaignProgressSupportService campaignProgressSupportService;

    @Transactional(rollbackFor = Exception.class)
    public void syncCampaignStat() {
        TenantIgnoreContext.setIgnore(true);
        try {
            List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectTaskStat();
            if (CollUtil.isEmpty(tasks)) {
                log.info("没有待统计任务");
                writeStatRefreshTimeToRedis();
                return;
            }
            log.info("需要同步的活动任务数量: {}", tasks.size());
            Set<Long> groupIds = new HashSet<>();

            for (EdmUmailCampaignTask task : tasks) {
                EdmUmailCampaign campaign = campaignMapper.selectById(task.getCampaignId());
                if (campaign == null) {
                    log.error("campaign is null id = {}", task.getCampaignId());
                    continue;
                }
                try {
                    syncTaskStat(task, campaign);
                } catch (Exception e) {
                    log.error("同步任务统计失败, taskId={}", task.getId(), e);
                    return;
                }
                if (task.getGroupId() != null) {
                    groupIds.add(task.getGroupId());
                }
            }
            // 活动统计完成后，同步关联客群的统计
            syncGroupStatByGroupIds(groupIds);

            // 无论是否有同步到任务，都写入Redis统计更新时间
            writeStatRefreshTimeToRedis();
        } finally {
            TenantIgnoreContext.clear();
        }
    }

    /**
     * 将统计更新时间写入Redis（查询所有有活动的租户+组织维度）
     * 每次定时任务执行都写入，确保列表始终能返回更新时间
     */
    private void writeStatRefreshTimeToRedis() {
        try {
            // 查询所有未删除活动涉及的租户+组织
            LambdaQueryWrapper<EdmUmailCampaign> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(EdmUmailCampaign::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .select(EdmUmailCampaign::getTenantId, EdmUmailCampaign::getOrgId)
                    .groupBy(EdmUmailCampaign::getTenantId, EdmUmailCampaign::getOrgId);
            List<EdmUmailCampaign> campaigns = campaignMapper.selectList(wrapper);

            String refreshTime = DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MINUTE_PATTERN);
            Set<String> writtenKeys = new HashSet<>();
            for (EdmUmailCampaign campaign : campaigns) {
                if (campaign.getTenantId() != null && campaign.getOrgId() != null) {
                    String key = String.format(CommonCachePrefix.UMAIL_CAMPAIGN_STAT_REFRESH,
                            campaign.getTenantId(), campaign.getOrgId());
                    if (writtenKeys.add(key)) {
                        RedisUtil.strSet(key, refreshTime);
                    }
                }
            }
        } catch (Exception e) {
            log.error("写入统计更新时间到Redis失败", e);
        }
    }

    /**
     * 统计任务发送
     *
     * @param task 任务
     */
    private void syncTaskStat(EdmUmailCampaignTask task, EdmUmailCampaign campaign) {
        JSONObject taskDetail = null;
        if (task.getUmailTaskId() != null) {
            try {
                taskDetail = edmUmailApiClientService.taskDetail(task.getUmailTaskId());
            } catch (Exception e) {
                log.warn("同步任务详情失败, taskId={}, umailTaskId={}", task.getId(), task.getUmailTaskId(), e);
            }
        }

        JSONObject trackData = edmUmailApiClientService.trackOverview(
                task.getUmailTaskId(),
                task.getTaskIdent()
        );

        if (trackData == null || StringUtils.hasText(trackData.getString("task_not_track"))) {
            log.warn("任务id= {} uMailTaskId={} 未开启追踪", task.getId(), task.getUmailTaskId());
            return;
        }
        if ("no_track_info".equalsIgnoreCase(trackData.getString("status"))) {
            log.warn("任务id= {} uMailTaskId={} 在uMail平台暂无跟踪数据, 状态: {}", task.getId(), task.getUmailTaskId(), trackData.getString("status"));
            return;
        }

        // 发送数
        task.setSendCount(trackData.getInteger("send_count"));
        // 成功数
        task.setSuccessCount(trackData.getInteger("real_send_count"));
        // 打开数
        task.setOpenCount(trackData.getInteger("open_total"));
        // 点击数
        task.setClickCount(trackData.getInteger("click_total"));
        // 联系人分类统计 获取退订数和无效数
        JSONObject mailListStatisticsData = edmUmailApiClientService.mailListStatistics(task.getUmailListId());
        if (Objects.nonNull(mailListStatisticsData)) {
            // 退订数
            task.setUnsubCount(mailListStatisticsData.getInteger("unsubscribe_num"));
            // 投诉数
            task.setComplainCount(mailListStatisticsData.getInteger("complaint_num"));
            // 无效数
            String invalidPer = mailListStatisticsData.getString("invalid_per");
            BigDecimal invalidRatio = PercentUtils.percentToBigDecimal(invalidPer);
            if (invalidRatio.compareTo(BigDecimal.ZERO) > 0) {
                task.setInvalidCount(invalidRatio.multiply(new BigDecimal(mailListStatisticsData.getInteger("count"))).intValue());
            }
        }
        // 任务状态
        task.setSendStatus(resolveTaskSendStatus(taskDetail));
        task.setLastSyncTime(new Date());
        campaignTaskMapper.updateByIdWithoutTenant(task);

        // 传入UMail返回的原始数据，用于提取第三方比率
        updateCampaignStat(task.getCampaignId(), campaign);
        billingSupportService.settleTaskBilling(task);
    }

    /**
     * 提取任务发送状态，兼容 UMail 文档中的 send_status / send_satus 拼写
     */
    private Integer resolveTaskSendStatus(JSONObject taskDetail) {
        if (taskDetail == null) {
            return null;
        }
        Integer sendStatus = taskDetail.getInteger("send_status");
        if (sendStatus == null) {
            sendStatus = taskDetail.getInteger("send_satus");
        }
        if (sendStatus == null) {
            sendStatus = taskDetail.getInteger("status");
        }
        return sendStatus;
    }

    /**
     * 汇总活动统计
     * 比率优先取UMail第三方返回值（send_ratio/open_ratio/click_ratio），
     * 单任务活动直接用UMail比率，多任务活动按sendCount加权；
     * 若UMail未返回比率则本地按count/sendCount计算
     *
     * @param campaignId 活动ID
     */
    private void updateCampaignStat(Long campaignId, EdmUmailCampaign campaign) {
        LambdaQueryWrapper<EdmUmailCampaignTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCampaignTask::getCampaignId, campaignId);
        List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectListWithoutTenant(wrapper);

        int sendCount = 0, successCount = 0, openCount = 0;
        int clickCount = 0, unsubCount = 0, invalidCount = 0, complainCount = 0, errorCount = 0;
        boolean canFinishCampaign = campaignProgressSupportService.canFinishCampaign(campaign, tasks);
        for (EdmUmailCampaignTask task : tasks) {
            sendCount += task.getSendCount() != null ? task.getSendCount() : 0;
            successCount += task.getSuccessCount() != null ? task.getSuccessCount() : 0;
            openCount += task.getOpenCount() != null ? task.getOpenCount() : 0;
            clickCount += task.getClickCount() != null ? task.getClickCount() : 0;
            unsubCount += task.getUnsubCount() != null ? task.getUnsubCount() : 0;
            invalidCount += task.getInvalidCount() != null ? task.getInvalidCount() : 0;
        }

        EdmUmailCampaignStat stat = campaignStatMapper.getByIdWithoutTenant(campaignId);
        boolean isNew = (stat == null);
        Long tenantId = resolveCampaignTenantId(campaignId, tasks);
        if (isNew) {
            stat = new EdmUmailCampaignStat();
            stat.setCampaignId(campaignId);
            stat.setCreateTime(new Date());
        }
        if (tenantId != null) {
            stat.setTenantId(tenantId);
        }
        stat.setSendCount(sendCount);
        stat.setSuccessCount(successCount);
        stat.setOpenCount(openCount);
        stat.setClickCount(clickCount);
        stat.setUnsubCount(unsubCount);
        stat.setInvalidCount(invalidCount);
        stat.setComplainCount(complainCount);
        stat.setErrorCount(errorCount);
        stat.setProgress(campaignProgressSupportService.resolveProgress(campaign, tasks));
        // 比率：优先使用UMail第三方返回的比率（单任务直接用，多任务时用最新trackData中的比率）
        BigDecimal sendBd = BigDecimal.valueOf(sendCount);
        stat.setSuccessRate(BigDecimal.valueOf(successCount)
                .divide(sendBd, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP));
        stat.setOpenRate(BigDecimal.valueOf(openCount)
                .divide(sendBd, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP));
        stat.setClickRate(BigDecimal.valueOf(clickCount)
                .divide(sendBd, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP));
        stat.setUnsubRate(BigDecimal.valueOf(unsubCount)
                .divide(sendBd, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP));
        stat.setStatTime(new Date());

        campaignStatMapper.insertOrUpdateWithoutTenant(stat);
        // 普通活动全部完成直接收口，智能优选额外要求整场活动已推进完毕
        if (!canFinishCampaign) {
            return;
        }
        campaignAutoFinishSupportService.tryFinishCampaign(campaignId);
    }

    /**
     * 忽略租户同步统计时，优先从任务取租户，兜底从活动主表取租户
     */
    private Long resolveCampaignTenantId(Long campaignId, List<EdmUmailCampaignTask> tasks) {
        Long tenantId = tasks.stream()
                .map(EdmUmailCampaignTask::getTenantId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (tenantId != null || campaignId == null) {
            return tenantId;
        }
        return campaignMapper.selectListWithoutTenant(
                        new LambdaQueryWrapper<EdmUmailCampaign>()
                                .select(EdmUmailCampaign::getTenantId)
                                .eq(EdmUmailCampaign::getId, campaignId)
                                .last("LIMIT 1"))
                .stream()
                .map(EdmUmailCampaign::getTenantId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * 按 groupId 集合增量同步客群统计。
     * 一次性批量查询、内存聚合、批量写入。
     */
    private void syncGroupStatByGroupIds(Set<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return;
        }
        log.info("活动统计完成，需要同步的关联客群数量: {}", groupIds.size());

        // 一次性查询所有关联客群的全量 task
        LambdaQueryWrapper<EdmUmailCampaignTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(EdmUmailCampaignTask::getGroupId, groupIds);
        List<EdmUmailCampaignTask> allTasks = campaignTaskMapper.selectListWithoutTenant(wrapper);

        // 按 groupId 分组
        Map<Long, List<EdmUmailCampaignTask>> groupTaskMap = allTasks.stream()
                .filter(task -> task.getGroupId() != null)
                .collect(Collectors.groupingBy(EdmUmailCampaignTask::getGroupId));

        // 一次性查询已有的客群统计记录
        Map<Long, EdmUmailCustomerGroupStat> existingStatMap = groupStatMapper
                .selectByIdsWithoutTenant(groupIds).stream()
                .collect(Collectors.toMap(EdmUmailCustomerGroupStat::getGroupId, s -> s));

        // 内存聚合所有客群统计
        List<EdmUmailCustomerGroupStat> statList = new ArrayList<>();
        Date now = new Date();
        for (Map.Entry<Long, List<EdmUmailCampaignTask>> entry : groupTaskMap.entrySet()) {
            Long groupId = entry.getKey();
            List<EdmUmailCampaignTask> tasks = entry.getValue();

            int openCount = 0, clickCount = 0, subCount = 0, unsubCount = 0, invalidCount = 0;
            Long tenantId = null;
            for (EdmUmailCampaignTask task : tasks) {
                openCount += task.getOpenCount() != null ? task.getOpenCount() : 0;
                clickCount += task.getClickCount() != null ? task.getClickCount() : 0;
                subCount += task.getSubCount() != null ? task.getSubCount() : 0;
                unsubCount += task.getUnsubCount() != null ? task.getUnsubCount() : 0;
                invalidCount += task.getInvalidCount() != null ? task.getInvalidCount() : 0;
                if (tenantId == null && task.getTenantId() != null) {
                    tenantId = task.getTenantId();
                }
            }

            EdmUmailCustomerGroupStat stat = existingStatMap.getOrDefault(groupId, new EdmUmailCustomerGroupStat());
            stat.setGroupId(groupId);
            stat.setOpenCount(openCount);
            stat.setClickCount(clickCount);
            stat.setSubCount(subCount);
            stat.setUnsubCount(unsubCount);
            stat.setExceptionCount(invalidCount);
            stat.setStatTime(now);
            if (tenantId != null) {
                stat.setTenantId(tenantId);
            }
            statList.add(stat);
        }

        // 批量写入
        if (CollUtil.isNotEmpty(statList)) {
            groupStatMapper.batchInsertOrUpdateWithoutTenant(statList);
        }
    }
}
