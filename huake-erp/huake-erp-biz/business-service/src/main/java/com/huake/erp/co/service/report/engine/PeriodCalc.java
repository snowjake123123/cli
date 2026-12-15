package com.huake.erp.co.service.report.engine;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.vo.resp.report.CoWrPeriodRangeVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;

/**
 * 工作报告中心-周期计算引擎（无状态纯函数）
 * <p>
 * 依据报告类型与周期参数计算周期起止时间与规范化周期标识；并提供提交截止时间计算。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Component
public class PeriodCalc {

    /**
     * 日期格式 yyyy-MM-dd
     */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 年月格式 yyyy-MM
     */
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /**
     * 时分格式 HH:mm
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * 系统默认时区
     */
    private static final ZoneId ZONE = ZoneId.systemDefault();

    /**
     * 计算指定报告类型与周期参数对应的周期区间
     *
     * @param reportType  报告类型：1日报 2周报 3月报 4季度复盘 5年度述职
     * @param periodParam 周期参数：日报 yyyy-MM-dd；周报 yyyy-MM-dd；月报 yyyy-MM；季度 yyyy-Qn；年度 yyyy
     * @return 周期区间（含起止时间与周期标识）
     */
    public CoWrPeriodRangeVo calc(Integer reportType, String periodParam) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        if (type == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告类型不合法");
        }
        if (CharSequenceUtil.isBlank(periodParam)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数不能为空");
        }
        String param = periodParam.trim();
        LocalDate start;
        LocalDate end;
        String periodKey;
        switch (type) {
            case DAILY -> {
                // 日报：当日 00:00:00 ~ 23:59:59，periodKey=yyyy-MM-dd
                LocalDate day = parseDate(param);
                start = day;
                end = day;
                periodKey = day.format(DATE_FORMATTER);
            }
            case WEEKLY -> {
                // 周报：周一 00:00:00 ~ 周日 23:59:59，periodKey=周一日期
                LocalDate monday = parseDate(param).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                start = monday;
                end = monday.plusDays(6);
                periodKey = monday.format(DATE_FORMATTER);
            }
            case MONTHLY -> {
                // 月报：月初 ~ 月末，periodKey=yyyy-MM
                YearMonth month = parseYearMonth(param);
                start = month.atDay(1);
                end = month.atEndOfMonth();
                periodKey = month.format(MONTH_FORMATTER);
            }
            case QUARTER -> {
                // 季度：yyyy-Qn 首末日，periodKey=yyyy-Qn
                int[] yearAndQuarter = parseQuarter(param);
                int year = yearAndQuarter[0];
                int quarterNo = yearAndQuarter[1];
                LocalDate firstDay = LocalDate.of(year, (quarterNo - 1) * 3 + 1, 1);
                start = firstDay;
                end = firstDay.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth());
                periodKey = year + "-Q" + quarterNo;
            }
            case ANNUAL -> {
                // 年度：1-1 ~ 12-31，periodKey=yyyy
                int year = parseYear(param);
                start = LocalDate.of(year, 1, 1);
                end = LocalDate.of(year, 12, 31);
                periodKey = String.valueOf(year);
            }
            default -> throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "不支持的报告类型");
        }
        CoWrPeriodRangeVo rangeVo = new CoWrPeriodRangeVo();
        rangeVo.setPeriodStart(toStartOfDay(start));
        rangeVo.setPeriodEnd(toEndOfDay(end));
        rangeVo.setPeriodKey(periodKey);
        return rangeVo;
    }

    /**
     * 计算提交截止时间：周期结束日 + 偏移天数，位于指定时分
     *
     * @param periodEnd    周期结束时间
     * @param offsetDays   提交截止偏移天数（负数=周期结束前 N 天，0=当日）
     * @param deadlineTime 提交截止时分 HH:mm（为空默认 23:59）
     * @return 提交截止时间
     */
    public Date calcDeadline(Date periodEnd, Integer offsetDays, String deadlineTime) {
        if (periodEnd == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期结束时间不能为空");
        }
        int offset = offsetDays == null ? 0 : offsetDays;
        LocalDate deadlineDate = LocalDateTime.ofInstant(periodEnd.toInstant(), ZONE).toLocalDate().plusDays(offset);
        LocalTime time = parseTime(deadlineTime);
        return Date.from(LocalDateTime.of(deadlineDate, time).atZone(ZONE).toInstant());
    }

    /**
     * 解析日期参数 yyyy-MM-dd
     *
     * @param param 参数
     * @return 日期
     */
    private LocalDate parseDate(String param) {
        try {
            return LocalDate.parse(param, DATE_FORMATTER);
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数格式应为 yyyy-MM-dd");
        }
    }

    /**
     * 解析年月参数 yyyy-MM
     *
     * @param param 参数
     * @return 年月
     */
    private YearMonth parseYearMonth(String param) {
        try {
            return YearMonth.parse(param, MONTH_FORMATTER);
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数格式应为 yyyy-MM");
        }
    }

    /**
     * 解析季度参数 yyyy-Qn，返回 [年份, 季度序号]
     *
     * @param param 参数
     * @return 长度为 2 的数组：下标 0 为年份，下标 1 为季度序号
     */
    private int[] parseQuarter(String param) {
        String[] parts = param.split("-");
        if (parts.length != 2 || !parts[1].startsWith("Q")) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数格式应为 yyyy-Qn");
        }
        int year;
        int quarterNo;
        try {
            year = Integer.parseInt(parts[0]);
            quarterNo = Integer.parseInt(parts[1].substring(1));
        } catch (NumberFormatException e) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数格式应为 yyyy-Qn");
        }
        if (quarterNo < 1 || quarterNo > 4) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "季度取值应为 Q1~Q4");
        }
        return new int[]{year, quarterNo};
    }

    /**
     * 解析年度参数 yyyy
     *
     * @param param 参数
     * @return 年份
     */
    private int parseYear(String param) {
        try {
            return Integer.parseInt(param);
        } catch (NumberFormatException e) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数格式应为 yyyy");
        }
    }

    /**
     * 解析时分参数，为空默认 23:59
     *
     * @param time 时分字符串
     * @return 时间
     */
    private LocalTime parseTime(String time) {
        if (CharSequenceUtil.isBlank(time)) {
            return LocalTime.of(23, 59);
        }
        try {
            return LocalTime.parse(time.trim(), TIME_FORMATTER);
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "提交截止时分格式应为 HH:mm");
        }
    }

    /**
     * 日期转当天 00:00:00
     *
     * @param date 日期
     * @return 时间
     */
    private Date toStartOfDay(LocalDate date) {
        return Date.from(date.atStartOfDay(ZONE).toInstant());
    }

    /**
     * 日期转当天 23:59:59
     *
     * @param date 日期
     * @return 时间
     */
    private Date toEndOfDay(LocalDate date) {
        return Date.from(date.atTime(LocalTime.of(23, 59, 59)).atZone(ZONE).toInstant());
    }
}
