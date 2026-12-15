package com.huake.erp.job.jobhandler.hr;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.service.attendance.HrAttConfirmAutomationService;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmOrgDto;
import com.huake.erp.security.model.SecurityUserInfo;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 考勤确认自动确认任务。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Component
@Slf4j
public class HrAttConfirmAutoJob {
    @Resource
    private HrAttConfirmAutomationService automationService;

    /**
     * 扫描到期的当前发送版本。
     */
    @XxlJob("hrAttConfirmAutoJobHandler")
    public void execute() {
        log.info("考勤确认自动确认任务 start");
        // 调度线程没有登录态，先发现组织，再恢复该组织上下文执行租户隔离查询。
        for (HrAttConfirmOrgDto row : automationService.pendingOrgs()) {
            SecurityUserInfo user = SecurityUserInfo.build(row.getTenantId(), row.getOrgId(), -1L);
            user.setRealName("系统");
            HuakeSecurityContextHolder.setContext(user);
            try {
                automationService.autoConfirmDue(row.getOrgId());
                automationService.processPendingChanges(row.getOrgId());
                automationService.processLinks(row.getOrgId());
            } catch (RuntimeException exception) {
                log.error("考勤确认后台补偿失败，tenantId={} orgId={}", row.getTenantId(), row.getOrgId(), exception);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }
        log.info("考勤确认自动确认任务 end");
    }
}
