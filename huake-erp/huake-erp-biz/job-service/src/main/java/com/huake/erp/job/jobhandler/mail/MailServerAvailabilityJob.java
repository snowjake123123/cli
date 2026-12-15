package com.huake.erp.job.jobhandler.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.mail.api.feign.RemoteMailServerAvailabilityService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 邮箱服务器可用性维护定时任务
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Slf4j
@Component
public class MailServerAvailabilityJob {

    @Resource
    private RemoteMailServerAvailabilityService remoteMailServerAvailabilityService;

    /**
     * 邮箱服务器可用性维护任务
     * 每天凌晨2点执行
     * 支持参数：enableOverseasTest=true/false 控制是否开启国外邮箱可用性测试
     */
    @XxlJob("mailServerAvailabilityJobHandler")
    public void mailServerAvailabilityJobHandler() {
        log.info("定时任务start【邮箱服务器可用性维护定时任务】");
        XxlJobHelper.log("定时任务begin【邮箱服务器可用性维护定时任务】============================{}", formatDate());

        try {
            // 获取任务参数，判断是否开启国外邮箱可用性测试
            String jobParam = XxlJobHelper.getJobParam();
            boolean enableOverseasTest = parseEnableOverseasTest(jobParam);

            log.info("邮箱服务器可用性维护任务参数：{}，是否开启国外测试：{}", jobParam, enableOverseasTest);
            XxlJobHelper.log("任务参数：{}，是否开启国外测试：{}", jobParam, enableOverseasTest);

            // 执行邮箱服务器可用性维护
            remoteMailServerAvailabilityService.mailServer(enableOverseasTest);
            log.info("=========== 定时任务【邮箱服务器可用性维护定时任务】执行完成 ===========");
            XxlJobHelper.log("邮箱服务器可用性维护任务执行完成");

        } catch (Exception e) {
            log.error("mailServerAvailabilityJobHandler exception", e);
            XxlJobHelper.log("邮箱服务器可用性维护任务执行失败: {}", e.getMessage());
        } finally {
            log.info("=========== 定时任务end【邮箱服务器可用性维护定时任务】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【邮箱服务器可用性维护定时任务】============================{}", formatDate());
        }
    }

    /**
     * 解析任务参数，判断是否开启国外测试
     * 参数格式：enableOverseasTest=true 或 enableOverseasTest=false
     *
     * @param jobParam 任务参数
     * @return 是否开启国外测试
     */
    private boolean parseEnableOverseasTest(String jobParam) {
        if (jobParam == null || jobParam.trim().isEmpty()) {
            return false; // 默认不开启国外测试
        }

        try {
            // 解析参数格式：enableOverseasTest=true
            String[] params = jobParam.split("=");
            if (params.length == 2 && "enableOverseasTest".equals(params[0].trim())) {
                return Boolean.parseBoolean(params[1].trim());
            }
        } catch (Exception e) {
            log.warn("解析任务参数失败：{}，使用默认值false", jobParam, e);
        }

        return false; // 默认不开启国外测试
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }
}
