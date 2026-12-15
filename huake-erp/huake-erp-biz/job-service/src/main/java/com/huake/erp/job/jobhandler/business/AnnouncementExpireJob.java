package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.service.BizOaAnnouncementService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 通知公告-定时任务
 *
 * <p>1. 待发布公告到点自动发布；2. 回收站中删除满 30 个自然日的信息物理清理。
 * 请在 xxl-job 后台为其配置执行计划（到点发布建议分钟级 cron，例如：0 * * * * ?）。</p>
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Slf4j
@Component
public class AnnouncementExpireJob {

    @Resource
    private BizOaAnnouncementService announcementService;

    /**
     * 公告定时任务：待发布到点发布 + 回收站满期物理清理
     */
    @XxlJob("announcementExpireJob")
    public void expireAnnouncement() {
        XxlJobHelper.log("通知公告定时任务开始：{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("通知公告定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        try {
            announcementService.cleanup();
            XxlJobHelper.log("通知公告定时任务结束，处理成功");
            XxlJobHelper.handleSuccess("通知公告定时任务处理成功");
        } catch (Exception e) {
            log.error("通知公告定时任务处理失败", e);
            XxlJobHelper.handleFail("通知公告定时任务处理失败：" + e.getMessage());
        }
    }
}
