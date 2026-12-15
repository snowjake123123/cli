package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.system.service.SysCalendarHolidayService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 日历节日同步任务
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Slf4j
@Component
public class SysCalendarHolidaySyncJob {

    @Resource
    private SysCalendarHolidayService calendarHolidayService;

    /**
     * 日历节日同步任务
     * 空参数默认同步当前年到后年
     * 支持参数：2026、2026-2027、startYear=2026,endYear=2027
     */
    @XxlJob("sysCalendarHolidaySyncJobHandler")
    public void sysCalendarHolidaySyncJobHandler() {
        XxlJobHelper.log("定时任务【日历节日同步】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        try {
            String jobParam = XxlJobHelper.getJobParam();
            XxlJobHelper.log("日历节日同步任务参数：{}", jobParam);
            Integer[] yearRange = parseYearParam(jobParam);
            String successMsg = calendarHolidayService.syncHoliday(yearRange[0], yearRange[1]);
            log.info(successMsg);
            XxlJobHelper.handleSuccess(successMsg);
        } catch (Exception e) {
            log.error("日历节日同步失败", e);
            XxlJobHelper.log("日历节日同步失败：{}", e.getMessage());
            XxlJobHelper.handleFail();
        }
    }

    private Integer[] parseYearParam(String jobParam) {
        Integer[] yearRange = new Integer[2];
        if (CharSequenceUtil.isBlank(jobParam)) {
            return yearRange;
        }
        String param = jobParam.trim();
        if (param.matches("\\d{4}")) {
            Integer year = parseYear(param);
            yearRange[0] = year;
            yearRange[1] = year;
            return yearRange;
        }
        if (param.matches("\\d{4}\\s*-\\s*\\d{4}")) {
            String[] items = param.split("-");
            yearRange[0] = parseYear(items[0]);
            yearRange[1] = parseYear(items[1]);
            return yearRange;
        }
        boolean parsed = false;
        String[] items = param.split("[,;&\\s]+");
        for (String item : items) {
            if (CharSequenceUtil.isBlank(item) || !item.contains("=")) {
                continue;
            }
            String[] keyValue = item.split("=");
            if (keyValue.length != 2) {
                continue;
            }
            if ("startYear".equals(keyValue[0].trim())) {
                yearRange[0] = parseYear(keyValue[1]);
                parsed = true;
            }
            if ("endYear".equals(keyValue[0].trim())) {
                yearRange[1] = parseYear(keyValue[1]);
                parsed = true;
            }
        }
        if (!parsed) {
            log.warn("节日同步参数格式不支持，将使用默认年份范围：{}", jobParam);
        }
        return yearRange;
    }

    private Integer parseYear(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            log.warn("节日同步年份参数解析失败：{}", value);
            return null;
        }
    }
}
