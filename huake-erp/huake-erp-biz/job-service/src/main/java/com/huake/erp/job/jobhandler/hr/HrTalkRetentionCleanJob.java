package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.service.HrTalkRetentionCleanService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 面谈记录留存清理任务（GGXM-2771 重构 4g/B11：按租户留存年限物理删除到期任务及全部关联，含操作记录）
 *
 * <p>执行时间建议排在面谈生成跑批（hrTalkAutoGenerateHandler）之后，如每日 3:00；
 * 起算点 = 任务创建时间，到期口径 create_time &lt; NOW() - retain_years 年。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Component
public class HrTalkRetentionCleanJob {

    @Resource
    private HrTalkRetentionCleanService hrTalkRetentionCleanService;

    /**
     * 留存清理入口（xxl-job-admin 注册 hrTalkRetentionCleanHandler，cron 每日一次）
     */
    @XxlJob("hrTalkRetentionCleanHandler")
    public void hrTalkRetentionCleanJobHandle() {
        Date now = new Date();
        XxlJobHelper.log("定时任务开始【面谈记录留存清理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务开始【面谈记录留存清理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));

        int cleaned = hrTalkRetentionCleanService.cleanExpired();

        Date end = new Date();
        XxlJobHelper.log("定时任务结束【面谈记录留存清理】 清理任务数={} 耗时={}ms >>> {}",
                cleaned, end.getTime() - now.getTime(), DateUtil.format(end, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务结束【面谈记录留存清理】 清理任务数={} 耗时={}ms >>> {}",
                cleaned, end.getTime() - now.getTime(), DateUtil.format(end, DatePattern.NORM_DATETIME_MS_FORMAT));
    }
}
