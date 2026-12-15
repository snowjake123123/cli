package com.huake.erp.edm.service.umail;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskBillingStatusEnum;
import com.huake.erp.model.system.vo.TenantEmailMarketingQuotaOperateContext;
import com.huake.erp.system.service.TenantEmailMarketingQuotaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * UMail营销活动结算支撑服务
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Slf4j
@Service
public class EdmUmailCampaignBillingSupportService {

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private TenantEmailMarketingQuotaService tenantEmailMarketingQuotaService;

    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;

    /**
     * 按活动维度尝试结算所有未完成结算的任务
     */
    public void settleCampaignBilling(Long campaignId) {
        if (campaignId == null) {
            return;
        }
        List<EdmUmailCampaignTask> tasks = campaignTaskMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTask>()
                        .eq(EdmUmailCampaignTask::getCampaignId, campaignId)
        );
        for (EdmUmailCampaignTask task : tasks) {
            settleTaskBilling(task);
        }
    }

    /**
     * 按任务维度尝试结算，计费结果未就绪时保持待结算
     */
    public void settleTaskBilling(EdmUmailCampaignTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        if (Objects.equals(task.getBillingStatus(), EdmUmailCampaignTaskBillingStatusEnum.SETTLED.getKey())) {
            return;
        }
        if (!isBillingReady(task)) {
            return;
        }

        EdmUmailCampaign campaign = campaignMapper.selectById(task.getCampaignId());
        if (campaign == null || campaign.getTenantId() == null) {
            updateTaskBillingError(task, "活动不存在，无法结算");
            return;
        }

        try {
            JSONObject billingStat = edmUmailApiClientService.taskBillingStat(task.getUmailTaskId(), task.getTaskIdent());
            if (!hasBillingResult(billingStat)) {
                updateTaskBillingError(task, "UMail计费结果未就绪");
                return;
            }

            long actualCost = resolveLongValue(billingStat, "actual", "actual_deduc");
            long rebateCost = resolveLongValue(billingStat, "rebate");
            long finalCost = Math.max(0L, actualCost - rebateCost);
            long reservedCost = task.getReservedCost() == null ? 0L : task.getReservedCost();
            String remark = buildQuotaRemark(campaign, task);
            boolean quotaAdjusted = Objects.equals(task.getActualCost(), finalCost)
                    && Objects.equals(task.getRebateCost(), rebateCost);

            if (!quotaAdjusted) {
                if (finalCost < reservedCost) {
                    long releaseCost = reservedCost - finalCost;
                    boolean released = tenantEmailMarketingQuotaService.releaseFrozenCount(
                            buildQuotaOperateContext(campaign), releaseCost, remark);
                    if (!released) {
                        updateTaskBillingError(task, "释放冻结营销点数失败");
                        return;
                    }
                } else if (finalCost > reservedCost) {
                    long extraCost = finalCost - reservedCost;
                    boolean settled = tenantEmailMarketingQuotaService.settleExtraCount(
                            buildQuotaOperateContext(campaign), extraCost, remark);
                    if (!settled) {
                        updateTaskBillingError(task, "补扣真实结算营销点数失败");
                        return;
                    }
                }
                // 先落库结算结果，作为重试时的幂等标记，避免重复释放/补扣
                task.setActualCost(finalCost);
                task.setRebateCost(rebateCost);
                task.setBillingErrorMsg(StrUtil.EMPTY);
                campaignTaskMapper.updateByIdWithoutTenant(task);
            }
            if (finalCost > 0) {
                boolean recorded = tenantEmailMarketingQuotaService.recordTaskConsumeLog(
                        buildQuotaOperateContext(campaign), task.getId(), finalCost, remark);
                if (!recorded) {
                    updateTaskBillingError(task, "记录营销点数消耗日志失败");
                    return;
                }
            }

            task.setActualCost(finalCost);
            task.setRebateCost(rebateCost);
            task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.SETTLED.getKey());
            task.setBillingTime(new Date());
            task.setBillingErrorMsg(StrUtil.EMPTY);
            campaignTaskMapper.updateByIdWithoutTenant(task);
        } catch (Exception e) {
            log.warn("UMail任务结算失败: taskId={}", task.getId(), e);
            updateTaskBillingError(task, "UMail任务结算异常: " + e.getMessage());
        }
    }

    /**
     * 是否满足结算前提：任务已进入终态
     */
    private boolean isBillingReady(EdmUmailCampaignTask task) {
        if (task.getUmailTaskId() == null && StrUtil.isBlank(task.getTaskIdent())) {
            return false;
        }
        Integer sendStatus = task.getSendStatus();
        return Objects.equals(sendStatus, 3)
                || Objects.equals(sendStatus, 4)
                || Objects.equals(sendStatus, -3)
                || Objects.equals(sendStatus, -4);
    }

    /**
     * 判断计费接口是否已返回有效结算数据
     */
    private boolean hasBillingResult(JSONObject billingStat) {
        if (billingStat == null || billingStat.isEmpty()) {
            return false;
        }
        String status = StrUtil.trim(billingStat.getString("status"));
        if (StrUtil.isNotBlank(status)
                && !StrUtil.equalsAnyIgnoreCase(status, "success", "success_and_check_ok")) {
            return false;
        }
        return billingStat.containsKey("actual")
                || billingStat.containsKey("actual_deduc")
                || billingStat.containsKey("point")
                || billingStat.containsKey("rebate");
    }

    /**
     * 记录待重试的结算异常信息
     */
    private void updateTaskBillingError(EdmUmailCampaignTask task, String errorMsg) {
        task.setBillingErrorMsg(StrUtil.sub(StrUtil.blankToDefault(errorMsg, ""), 0, 500));
        campaignTaskMapper.updateByIdWithoutTenant(task);
    }

    /**
     * 构建额度日志备注
     */
    private String buildQuotaRemark(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        return dispatchSupportService.buildTaskQuotaRemark(campaign, task.getId());
    }

    /**
     * 结算属于后台自动流程，统一记为系统操作并保留活动机构维度
     */
    private TenantEmailMarketingQuotaOperateContext buildQuotaOperateContext(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return null;
        }
        return TenantEmailMarketingQuotaOperateContext.system(campaign.getTenantId(), campaign.getOrgId(), campaign.getName());
    }

    /**
     * 兼容多个字段名读取长整型
     */
    private long resolveLongValue(JSONObject jsonObject, String... keys) {
        if (jsonObject == null || keys == null) {
            return 0L;
        }
        for (String key : keys) {
            if (StrUtil.isBlank(key)) {
                continue;
            }
            Long value = jsonObject.getLong(key);
            if (value != null) {
                return value;
            }
            Object rawValue = jsonObject.get(key);
            if (rawValue != null && StrUtil.isNotBlank(String.valueOf(rawValue))) {
                try {
                    return Long.parseLong(String.valueOf(rawValue));
                } catch (NumberFormatException ignore) {
                    log.warn("UMail计费字段解析失败: key={}, value={}", key, rawValue);
                }
            }
        }
        return 0L;
    }
}
