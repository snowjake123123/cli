package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.co.service.CoHolidayService;
import com.huake.erp.hr.service.attendance.HrAttHolidayService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 行政考勤节假日同步任务（平台标准库刷新 + 组织法定节假日生成）。
 *
 * <p>两阶段单入口：
 * ① 平台标准库刷新（co 域）：对本年与次年抓取第三方节假日数据，与标准库全量比对补齐；
 * ② 组织法定节假日生成（考勤域）：为全部有效组织按组织 × 年份幂等生成 hr_att_holiday。
 * 阶段① 的单年失败不阻断阶段②：标准库已有数据仍可参与生成。</p>
 *
 * <p>调度频率为每月 1、10、20、25 日 02:00，与 PRD §3.6.4.1.3「12/1~12/31 每日检查」
 * 的差异及风险窗口见 需求/attendance/设计/07-节假日标准库与同步任务-变更SQL.sql。</p>
 *
 * @author lwk
 * @since 2026-09-22
 */
@Slf4j
@Component
public class HrAttHolidaySyncJob {

    @Resource
    private CoHolidayService coHolidayService;

    @Resource
    private HrAttHolidayService hrAttHolidayService;

    /**
     * 考勤节假日同步任务，无参数。
     */
    @XxlJob("hrAttHolidaySyncJobHandler")
    public void hrAttHolidaySyncJobHandler() {
        XxlJobHelper.log("定时任务【考勤节假日同步】开始 {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        int currentYear = DateUtil.year(new Date());
        int[] years = {currentYear, currentYear + 1};
        try {
            // 阶段①：平台标准库刷新（当年 + 次年），单年失败不阻断
            XxlJobHelper.log(coHolidayService.refreshYears(years));
            // 阶段②：全部组织按组织 × 年份幂等生成，组织范围不缩小（首次生成由任务兜底）
            String summary = hrAttHolidayService.generateForAllOrgs(years);
            log.info("考勤节假日同步完成：{}", summary);
            XxlJobHelper.handleSuccess(summary);
        } catch (Exception e) {
            log.error("考勤节假日同步失败", e);
            XxlJobHelper.handleFail("考勤节假日同步失败：" + e.getMessage());
        }
    }
}
