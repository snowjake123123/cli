package com.huake.erp.job.jobhandler.crm;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.crm.service.CrmJobService;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 以天为单位的定时任务
 *
 * @author heyangyang
 * @since 2023-02-20
 */
@Slf4j
@Component
public class CustomerFollowedUpDayJob {

    @Resource
    private CrmJobService crmJobService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private SysOrganizationService sysOrganizationService;

    /**
     * 未成交无跟进
     */
    @XxlJob("followUpAndReleaseCustomersJob")
    public void followUpAndReleaseCustomersJob() {
        XxlJobHelper.log("客户定时任务释放公海+释放公海定时任务============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("客户定时任务释放公海+释放公海定时任务============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        // 记录成功任务个数
        AtomicReference<Integer> totalTasks = new AtomicReference<>(0);
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);
        List<String> failedOrganizations = new ArrayList<>();
        // 获取所有的租户
        List<Long> tenantIds = sysTenantMapper.getAllTenantId();
        for (Long tenantId : tenantIds) {
            // 根据租户获取组织信息
            List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            totalTasks.getAndSet(totalTasks.get() + organizations.size());
            for (SysOrganization organization : organizations) {
                SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
                HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(tenantId, organization.getOrgId(), -1L));
                try {
                    log.info("客户定时任务, 组织id:{}, 组织名称：{}", organization.getOrgId(), organization.getOrgName());
                    handlerCustomer(tenantId, organization, successTasks);
                } catch (Exception e) {
                    log.error("客户定时任务,执行异常了 {}, 组织id:{}, 组织名称：{}", e.getMessage(), organization.getOrgId(), organization.getOrgName(), e);
                    failedOrganizations.add(organization.getOrgId() + ":" + organization.getOrgName());
                } finally {
                    if (previous == null) {
                        HuakeSecurityContextHolder.clearContext();
                    } else {
                        HuakeSecurityContextHolder.setContext(previous);
                    }
                }
            }
        }
        log.info("客户定时任务释放公海+释放公海定时任务结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        //返回XXL-JOB执行备注
        String result = CharSequenceUtil.format("组织总数:{}，成功:{}，失败:{}，失败组织:{}",
                totalTasks.get(), successTasks.get(), failedOrganizations.size(), failedOrganizations);
        if (CollUtil.isNotEmpty(failedOrganizations)) {
            XxlJobHelper.handleFail(result);
            return;
        }
        XxlJobHelper.handleSuccess(CharSequenceUtil.format(xxlSuccessResponse, totalTasks.get(), successTasks.get()));
    }

    /**
     * 按组织补齐客户索引的待跟进字段，参数为 orgId 或 orgId,batchSize。
     */
    @XxlJob("crmFollowupEsBackfill")
    public void backfillFollowupEs() {
        String[] arguments = XxlJobHelper.getJobParam().trim().split(",");
        Long orgId = Long.valueOf(arguments[0].trim());
        int batchSize = arguments.length > 1 ? Integer.parseInt(arguments[1].trim()) : 500;
        SysOrganization organization = sysOrganizationService.getById(orgId);
        if (organization == null || batchSize <= 0) {
            XxlJobHelper.handleFail("请指定有效的组织 ID 和批次大小");
            return;
        }
        long processed = crmCustomerEsService.backfillFollowupEs(orgId, organization.getTenantId(), batchSize);
        XxlJobHelper.handleSuccess("组织 " + orgId + " 本次处理客户数 " + processed);
    }

    private void handlerCustomer(Long tenantId, SysOrganization organization, AtomicReference<Integer> successTasks) {
        crmJobService.jobHighSeasPond(tenantId, organization.getOrgId(), null);

        // 客户多余库容处理
        log.info("客户定时任务释放公海+客户库容释放开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        crmJobService.removalExcessStorageCapacity(tenantId, organization.getOrgId());
        log.info("客户定时任务释放公海+客户库容释放结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        successTasks.getAndSet(successTasks.get() + 1);
    }

}
