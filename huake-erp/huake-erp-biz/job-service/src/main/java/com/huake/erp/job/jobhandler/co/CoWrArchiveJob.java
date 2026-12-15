package com.huake.erp.job.jobhandler.co;

import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.service.report.CoWrArchiveService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-自动归档定时任务（每日 02:00）
 * <p>
 * 扫描到达自动归档时点（审阅完成时点 + 自动归档天数）的已审阅报告并逐条归档；
 * 单条失败不回滚整体。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Component
public class CoWrArchiveJob {

    /**
     * 系统操作人名称
     */
    private static final String SYSTEM_OPERATOR = "系统";

    @Resource
    private CoWrArchiveService coWrArchiveService;

    /**
     * 执行自动归档
     */
    @XxlJob("coWrArchiveJob")
    public void coWrArchiveJob() {
        XxlJobHelper.log("工作报告中心-自动归档任务开始");
        List<CoWrRecord> candidates = coWrArchiveService.autoArchiveCandidates(new Date());
        if (candidates == null || candidates.isEmpty()) {
            XxlJobHelper.log("工作报告中心-自动归档任务结束：无待归档记录");
            return;
        }
        int success = 0;
        int fail = 0;
        for (CoWrRecord record : candidates) {
            try {
                if (coWrArchiveService.archiveOne(record.getRecordId(), SYSTEM_OPERATOR)) {
                    success++;
                }
            } catch (Exception ex) {
                fail++;
                log.error("工作报告自动归档失败，recordId={}", record.getRecordId(), ex);
                XxlJobHelper.log("工作报告自动归档失败，recordId=" + record.getRecordId());
            }
        }
        XxlJobHelper.log("工作报告中心-自动归档任务结束：成功 {} 条，失败 {} 条", success, fail);
    }
}
