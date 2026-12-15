package com.huake.erp.edm.service.umail;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * UMails 活动数据清理
 *
 * @author xiaokang
 * @since 2026-03-30
 */
@Slf4j
@Service
public class EdmUMailDataClearService {

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    @Resource
    private EdmUmailCampaignMapper edmUmailCampaignMapper;

    @Resource
    private EdmUmailCampaignTaskMapper edmUmailCampaignTaskMapper;

    @Value("${umail.clear.day:90}")
    private long uMailClearDay;

    public void clear() {
        // 查询所有已结束且大于umailClearDay天的营销活动
        Date timeThreshold = Date.from(LocalDateTime.now().minusDays(uMailClearDay).atZone(ZoneId.systemDefault()).toInstant());

        LambdaQueryWrapper<EdmUmailCampaign> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCampaign::getStatus, EdmUmailCampaignStatusEnum.FINISHED.getKey())
                .eq(EdmUmailCampaign::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .isNull(EdmUmailCampaign::getClearDate)
                .lt(EdmUmailCampaign::getEndTime, timeThreshold);

        List<EdmUmailCampaign> campaigns = edmUmailCampaignMapper.selectListWithoutTenant(wrapper);
        if (campaigns != null && !campaigns.isEmpty()) {
            for (EdmUmailCampaign campaign : campaigns) {
                clearByCampaignId(campaign.getId());
            }
            // 更新清理时间
            edmUmailCampaignMapper.updateClearDate(new Date(), campaigns.stream().map(EdmUmailCampaign::getId).toList());
        }
    }

    public void clearByCampaignId(Long campaignId) {
        clearByCampaignId(campaignId, true, true);
    }

    /**
     * 前台交互删除时严格同步清理UMail远端资源，任一失败直接抛异常
     *
     * @param campaignId 活动ID
     */
    public void clearByCampaignIdStrict(Long campaignId) {
        clearByCampaignId(campaignId, false, false);
    }

    /**
     * 按活动ID清理UMail远端资源和本地任务数据
     *
     * @param campaignId           活动ID
     * @param ignoreDeleteException 是否忽略远端删除异常
     * @param ignoreTenantLine     是否忽略租户拦截器
     */
    private void clearByCampaignId(Long campaignId, boolean ignoreDeleteException, boolean ignoreTenantLine) {
        if (campaignId == null) {
            return;
        }
        LambdaQueryWrapper<EdmUmailCampaignTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EdmUmailCampaignTask::getCampaignId, campaignId);
        List<EdmUmailCampaignTask> tasks = ignoreTenantLine
                ? edmUmailCampaignTaskMapper.selectListWithoutTenant(wrapper)
                : edmUmailCampaignTaskMapper.selectList(wrapper);

        if (tasks == null || tasks.isEmpty()) {
            return;
        }

        Set<Long> deletedTplIds = new HashSet<>();
        Set<Long> deletedTaskIds = new HashSet<>();
        Set<Long> deletedListIds = new HashSet<>();
        for (EdmUmailCampaignTask task : tasks) {
            deleteTemplate(task.getUmailTplId(), deletedTplIds, ignoreDeleteException);
            deleteTask(task.getUmailTaskId(), deletedTaskIds, ignoreDeleteException);
            deleteMailList(task.getUmailListId(), deletedListIds, ignoreDeleteException);
        }
        edmUmailCampaignTaskMapper.deleteByIds(tasks.stream().map(EdmUmailCampaignTask::getId).toList());
    }

    /**
     * 删除活动关联的UMail模板
     */
    private void deleteTemplate(Long tplId, Set<Long> deletedTplIds, boolean ignoreDeleteException) {
        if (tplId == null || !deletedTplIds.add(tplId)) {
            return;
        }
        if (ignoreDeleteException) {
            try {
                edmUmailApiClientService.templateDel(tplId);
            } catch (Exception e) {
                log.error("删除任务模板失败: tplId={}", tplId, e);
            }
            return;
        }
        edmUmailApiClientService.templateDel(tplId);
    }

    /**
     * 删除活动关联的UMail任务
     */
    private void deleteTask(Long taskId, Set<Long> deletedTaskIds, boolean ignoreDeleteException) {
        if (taskId == null || !deletedTaskIds.add(taskId)) {
            return;
        }
        if (ignoreDeleteException) {
            try {
                edmUmailApiClientService.taskDel(taskId);
            } catch (Exception e) {
                log.error("删除任务失败: taskId={}", taskId, e);
            }
            return;
        }
        edmUmailApiClientService.taskDel(taskId);
    }

    /**
     * 删除活动关联的UMail联系人分类
     */
    private void deleteMailList(Long listId, Set<Long> deletedListIds, boolean ignoreDeleteException) {
        if (listId == null || !deletedListIds.add(listId)) {
            return;
        }
        if (ignoreDeleteException) {
            try {
                edmUmailApiClientService.mailListDel(listId);
            } catch (Exception e) {
                log.error("删除联系人分类失败: listId={}", listId, e);
            }
            return;
        }
        edmUmailApiClientService.mailListDel(listId);
    }

}
