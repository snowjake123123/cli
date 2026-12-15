package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.service.HrTalkGenerateService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 面谈自动生成任务（每天凌晨两点按最近成功提交日期和偏移天数生成面谈任务）
 *
 * <p>每天凌晨两点仅处理本分钟到期的偏移规则；任何失败、漏跑或停机均不补生成。
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Slf4j
@Component
public class HrTalkGenerateJob {

    @Resource
    private HrTalkGenerateService hrTalkGenerateService;

    /**
     * 面谈自动生成入口（xxl-job-admin 注册 hrTalkAutoGenerateHandler，cron 为 0 0 2 * * ?）。
     */
    @XxlJob("hrTalkAutoGenerateHandler")
    public void hrTalkGenerateJobHandle() {
        Date now = new Date();
        XxlJobHelper.log("定时任务开始【面谈自动生成】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务开始【面谈自动生成】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));

        int generated = hrTalkGenerateService.autoGenerate();

        Date end = new Date();
        XxlJobHelper.log("定时任务结束【面谈自动生成】 生成任务数={} 耗时={}ms >>> {}",
                generated, end.getTime() - now.getTime(), DateUtil.format(end, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务结束【面谈自动生成】 生成任务数={} 耗时={}ms >>> {}",
                generated, end.getTime() - now.getTime(), DateUtil.format(end, DatePattern.NORM_DATETIME_MS_FORMAT));
    }
}
