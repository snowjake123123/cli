package com.huake.erp.job.jobhandler.conference;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.co.service.CoConferenceMgtService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-03-02
 */

@Slf4j
@Component
public class ConferenceStartJob {

    @Resource
    private CoConferenceMgtService coConferenceMgtService;

    /**
     * 会议自动开始结束 定时任务
     */
    @XxlJob("conferenceAutoStartOrEndHandler")
    public void conferenceAutoStartOrEndHandler() {
        XxlJobHelper.log("定时任务【会议自动开始or结束】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        String successMsg = coConferenceMgtService.autoStartOrEndHandler();
        XxlJobHelper.handleSuccess(successMsg);
    }
}
