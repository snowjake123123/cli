package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.common.service.ArchiveMainChatRelationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 沟通记录定时任务（支持指定同步日期）
 *
 * @author 苗朝府
 * @since 2025-12-02
 */
@Slf4j
@Component
public class CommunicateRecordJob {

    // 日期格式化器（匹配XXL-Job传入的参数格式）
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Resource
    private ArchiveMainChatRelationService archiveMainChatRelationService;

    @XxlJob("communicateRecordJob")
    public void queryAndSave() {
        log.info("沟通记录定时任务执行开始:" + System.currentTimeMillis());

        // 1. 获取XXL-Job任务参数（格式：yyyy-MM-dd，如2025-12-06）
        String jobParam = XxlJobHelper.getJobParam();
        LocalDate targetDate = LocalDate.now(); // 默认使用当天

        // 2. 解析任务参数（失败则用默认日期）
        if (jobParam != null && !jobParam.trim().isEmpty()) {
            try {
                targetDate = LocalDate.parse(jobParam.trim(), DATE_FORMATTER);
                log.info("XXL-Job传入同步日期：{}", targetDate);
            } catch (DateTimeParseException e) {
                log.error("任务参数日期格式错误（需为yyyy-MM-dd），使用默认日期：{}", targetDate, e);
            }
        } else {
            log.info("未传入任务参数，使用默认日期：{}", targetDate);
        }

        // 3. 调用Service执行同步（传入指定日期）
        archiveMainChatRelationService.syncMainChatRelation(targetDate);

        log.info("沟通记录定时任务执行结束:" + System.currentTimeMillis());
    }
}
