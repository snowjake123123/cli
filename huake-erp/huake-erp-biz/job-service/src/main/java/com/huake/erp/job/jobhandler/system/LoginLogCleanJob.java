package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.user.service.SysLoginLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 登录日志过期清理
 *
 * @author kimi
 * @since 2024-02-18
 **/
@Slf4j
@Component
public class LoginLogCleanJob {

    @Resource
    private SysLoginLogService loginLogService;


    /**
     * 登录日志过期清理 定时任务
     */
    @XxlJob("loginLogCleanJob")
    public void loginLogCleanJobHandler() {
        XxlJobHelper.log("定时任务【登录日志过期清理】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        String successMsg = loginLogService.doClean();
        XxlJobHelper.handleSuccess(successMsg);
    }
}
