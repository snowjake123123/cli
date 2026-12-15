package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.service.attendance.HrAttSignInService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 行政考勤-工作签到过期关单任务（XXL-Job，建议每分钟执行）。
 *
 * <p>按组织最新设置计算截止时间，扫描已经到期且仍为「签到中」的记录，
 * 置为「异常」并写入固定原因「未签退」；不补造签退时间、定位、照片与持续时长。
 * 关单后员工方可发起新签到（否则提交被 72885 拦截）；列表/详情立即展示
 * 「异常/未签退」。APP current 接口对过期记录只读返回空，落库由本任务负责。</p>
 *
 * @author lwk
 * @since 2026-09-28
 */
@Slf4j
@Component
public class HrAttSignInCloseJob {

    @Resource
    private HrAttSignInService hrAttSignInService;

    /**
     * 工作签到过期关单任务，无参数；分批 CAS，可安全重复执行。
     */
    @XxlJob("hrAttSignInCloseJobHandler")
    public void hrAttSignInCloseJobHandler() {
        XxlJobHelper.log("定时任务【工作签到过期关单】开始 {}",
                DateUtil.format(DateUtil.date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        int closed = hrAttSignInService.closeExpiredSignIns();
        String summary = "工作签到过期关单完成，本次关单 " + closed + " 条";
        log.info(summary);
        XxlJobHelper.handleSuccess(summary);
    }
}
