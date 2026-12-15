package com.huake.erp.job.jobhandler.edm;

import com.huake.erp.edm.marketing.exhibition.service.BizExhibitionMarketingSyncService;
import com.huake.erp.edm.marketing.exhibition.service.BizExhibitionService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 展会数据爬取定时任务（世展网国内展会）。
 *
 * <p>数据来源：世展网（https://www.shifair.com）国内展会列表。</p>
 * <p>爬取范围：当年7月及之后举办的国内展会。</p>
 * <p>执行频率：由 xxl-job 调度中心 CRON 控制（默认每天凌晨2点）。</p>
 * <p>执行器：jh-job-executor；handler：{@code bizExhibitionCrawlJob}。</p>
 *
 * @author mcf
 * @since 2026-07-09
 */
@Slf4j
@Component
public class BizExhibitionCrawlJob {

    @Resource
    private BizExhibitionService bizExhibitionService;

    @Resource
    private BizExhibitionMarketingSyncService exhibitionMarketingSyncService;

    /**
     * 展会爬取定时任务（xxl-job 调度）。
     *
     * <p>先爬取并入库展会数据，再将数据同步至营销模块。</p>
     * <p>调度中心的阻塞策略建议配置为 SERIAL_EXECUTION，避免上一次未结束时重复触发。</p>
     */
    @XxlJob("bizExhibitionCrawlJob")
    public void crawl() {
        XxlJobHelper.log("展会数据爬取定时任务开始");
        log.info("=========== 展会数据爬取定时任务开始");
        try {
            int count = bizExhibitionService.crawlAndSave();
            XxlJobHelper.log("展会爬取完成，入库 {} 条", count);
            log.info("展会爬取定时任务结束，入库 {} 条", count);

            try {
                exhibitionMarketingSyncService.syncToMarketing();
                XxlJobHelper.log("展会数据同步至营销模块完成");
            } catch (Exception syncEx) {
                // 同步失败不影响爬取结果，记录日志后继续
                log.error("展会数据同步至营销模块失败", syncEx);
                XxlJobHelper.log("展会数据同步至营销模块失败：{}", syncEx.getMessage());
            }

            XxlJobHelper.handleSuccess();
        } catch (Exception e) {
            log.error("展会数据爬取定时任务执行失败", e);
            XxlJobHelper.handleFail("展会数据爬取定时任务执行失败：" + e.getMessage());
        }
    }
}
