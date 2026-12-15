package com.huake.erp.job.jobhandler.hr;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.service.attendance.HrAttApplyEventService;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventOrgDto;
import com.huake.erp.security.model.SecurityUserInfo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 行政考勤申请可靠事件兜底任务。
 *
 * <p>实时消费走 RocketMQ 触发，本任务作为兜底补偿实时消息发送失败或丢失、
 * 恢复实例宕机后租约到期的事件、驱动失败退避到期的事件重试。
 * XXL 调度线程无用户上下文：组织发现走忽略租户的专用 SQL，
 * 逐组织恢复安全上下文后执行，多实例并发由数据库条件更新裁决。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@Component
public class HrAttApplyEventJob {

    /**
     * 单租户组织单轮扫描的处理上限。
     */
    private static final int BATCH_LIMIT = 100;

    @Resource
    private HrAttApplyEventService eventService;

    /**
     * 执行申请组审批后可靠事件兜底处理。
     */
    @XxlJob("hrAttApplyEventJobHandler")
    public void execute() {
        log.info("行政考勤申请可靠事件兜底任务 start");
        // 跨租户发现查询忽略租户条件（无上下文线程），组织内数据隔离由逐组织恢复上下文保证
        List<HrAttApplyEventOrgDto> orgRows = eventService.listPendingEventOrgs();
        int processed = 0;
        int fail = 0;
        for (HrAttApplyEventOrgDto row : orgRows) {
            SecurityUserInfo user = new SecurityUserInfo();
            user.setTenantId(row.getTenantId());
            user.setOrgId(row.getOrgId());
            user.setUserId(-1L);
            user.setRealName("系统");
            HuakeSecurityContextHolder.setContext(user);
            try {
                processed += eventService.processDueEvents(row.getOrgId(), BATCH_LIMIT);
            } catch (Exception ex) {
                fail++;
                log.error("考勤申请可靠事件兜底批次执行失败 tenantId={} orgId={}", row.getTenantId(), row.getOrgId(), ex);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }
        String summary = "考勤申请可靠事件兜底处理完成，处理 " + processed + " 条，失败组织 " + fail + " 个";
        if (fail > 0) {
            XxlJobHelper.handleFail(summary);
        } else {
            XxlJobHelper.handleSuccess(summary);
        }
        log.info("行政考勤申请可靠事件兜底任务 end，{}", summary);
    }
}
