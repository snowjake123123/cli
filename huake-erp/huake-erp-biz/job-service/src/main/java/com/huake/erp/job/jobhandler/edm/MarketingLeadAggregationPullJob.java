package com.huake.erp.job.jobhandler.edm;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationPullService;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationPullResultDto;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 线索聚合拉取任务
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Slf4j
@Component
public class MarketingLeadAggregationPullJob {

    @Resource
    private MarketingLeadAggregationPullService pullService;

    @XxlJob("douyinLaikeLeadPullHandler")
    public void douyinLaikeLeadPullHandler() {
        String executorParam = XxlJobHelper.getJobParam();
        XxlJobHelper.log("抖音来客线索拉取任务开始：{}，参数：{}", DateUtil.formatDateTime(new Date()), executorParam);
        try {
            MarketingLeadAggregationPullResultDto resultDto = pullService.pull(executorParam);
            XxlJobHelper.log("抖音来客线索拉取任务结束：{}", resultDto);
            log.info("抖音来客线索拉取任务完成, result={}", resultDto);
            if (resultDto.getFailedSources() > 0 || resultDto.getFailedCount() > 0) {
                XxlJobHelper.handleFail();
                return;
            }
            XxlJobHelper.handleSuccess();
        } catch (Exception ex) {
            log.error("抖音来客线索拉取任务异常", ex);
            XxlJobHelper.log("抖音来客线索拉取任务异常：{}", ex.getMessage());
            XxlJobHelper.handleFail();
        }
    }
}
