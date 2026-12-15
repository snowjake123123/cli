package com.huake.erp.job.jobhandler.crm;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.crm.service.CrmDuplicateScanExecutor;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 重复客户扫描定时任务
 * cron: 0 0 4 * * ? (每日凌晨4点)
 *
 * @author lwk
 * @since 2026-03-04
 */
@Slf4j
@Component
public class CrmDuplicateScanJob {

    @Resource
    private CrmDuplicateScanExecutor crmDuplicateScanExecutor;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private SysOrganizationService sysOrganizationService;

    @XxlJob("crmDuplicateScanJob")
    public void execute() {
        XxlJobHelper.log("重复客户扫描任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("重复客户扫描任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        AtomicReference<Integer> totalTasks = new AtomicReference<>(0);
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);

        List<Long> tenantIds = sysTenantMapper.getAllTenantId();
        for (Long tenantId : tenantIds) {
            List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            totalTasks.getAndSet(totalTasks.get() + organizations.size());
            for (SysOrganization organization : organizations) {
                try {
                    log.info("重复客户扫描开始, 组织id:{}, 组织名称：{}", organization.getOrgId(), organization.getOrgName());
                    crmDuplicateScanExecutor.scanDuplicateCustomers(organization.getOrgId(), tenantId);
                    successTasks.getAndSet(successTasks.get() + 1);
                    log.info("重复客户扫描结束, 组织id:{}, 组织名称：{}", organization.getOrgId(), organization.getOrgName());
                } catch (Exception e) {
                    log.error("重复客户扫描异常, 组织id:{}, 组织名称：{}, 异常:{}",
                            organization.getOrgId(), organization.getOrgName(), e.getMessage(), e);
                }
            }
        }

        log.info("重复客户扫描任务结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        String successMsg = CharSequenceUtil.format(AuthXXLJobMsg.XXL_SUCCESS_RESPONSE, totalTasks, successTasks);
        XxlJobHelper.handleSuccess(successMsg);
    }
}
