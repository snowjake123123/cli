package com.huake.erp.job.jobhandler.hr;

import com.huake.erp.hr.service.attendance.HrAttImportCleanupService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 考勤导入七天未确认暂存清理入口，建议由XXL-JOB每天凌晨调度。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Slf4j
@Component
public class HrAttImportDraftCleanupJob {
    @Resource
    private HrAttImportCleanupService cleanupService;

    /**
     * 全局发现忽略租户，批次内恢复系统上下文后清理，不依赖登录用户。
     */
    @XxlJob("hrAttImportDraftCleanupJobHandler")
    public void execute() {
        log.info("考勤导入暂存清理任务开始");
        int deleted = cleanupService.cleanupExpired();
        XxlJobHelper.handleSuccess("考勤导入暂存清理完成，删除批次：" + deleted);
        log.info("考勤导入暂存清理任务完成，deleted={}", deleted);
    }
}
