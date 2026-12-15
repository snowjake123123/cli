package com.huake.erp.common.tools.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 久火专用工具类
 * 同比、环比日期获取工具类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-08
 */
public class JHDateComparisonUtils {

    private static final String DEFAULT_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private static final String DATE_PATTERN = "yyyy-MM-dd";
    private static final String TIME_PATTERN = "HH:mm:ss";

    /**
     * 获取同比日期（去年同一天）
     * @param date 基准日期
     * @return 去年同一天的日期
     */
    public static Date getYearOverYearDate(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);

        // 处理闰年2月29日的情况
        if (isFebruary29(calendar)) {
            calendar.add(Calendar.YEAR, -1);
            calendar.set(Calendar.MONTH, Calendar.FEBRUARY);
            calendar.set(Calendar.DAY_OF_MONTH, 28);
        } else {
            calendar.add(Calendar.YEAR, -1);
        }

        return calendar.getTime();
    }

    /**
     * 获取环比日期（上月同一天）
     * @param date 基准日期
     * @return 上月同一天的日期，若不存在则返回上月最后一天
     */
    public static Date getMonthOverMonthDate(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);

        int originalDay = calendar.get(Calendar.DAY_OF_MONTH);
        calendar.add(Calendar.MONTH, -1);

        // 获取上月实际最大天数
        int lastMonthMaxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        calendar.set(Calendar.DAY_OF_MONTH, Math.min(originalDay, lastMonthMaxDay));

        return calendar.getTime();
    }

    /**
     * 判断是否是2月29日
     */
    private static boolean isFebruary29(Calendar calendar) {
        return calendar.get(Calendar.MONTH) == Calendar.FEBRUARY
                && calendar.get(Calendar.DAY_OF_MONTH) == 29;
    }

    /**
     * 日期转字符串（默认格式：yyyy-MM-dd HH:mm:ss）
     */
    public static String format(Date date) {
        return format(date, DEFAULT_PATTERN);
    }

    /**
     * 日期转字符串（指定格式）
     */
    public static String format(Date date, String pattern) {
        if (date == null) {
            return null;
        }
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(date);
    }

    /**
     * 字符串转日期（默认格式：yyyy-MM-dd HH:mm:ss）
     */
    public static Date parse(String dateStr) throws ParseException {
        return parse(dateStr, DEFAULT_PATTERN);
    }

    /**
     * 字符串转日期（指定格式）
     */
    public static Date parse(String dateStr, String pattern) throws ParseException {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        return new SimpleDateFormat(pattern, Locale.getDefault()).parse(dateStr);
    }

    /**
     * 获取某天的开始时间（00:00:00）
     */
    public static Date getStartOfDay(Date date) {
        return TimeUtil.getStartOfDay(date);
    }

    /**
     * 获取某天的结束时间（23:59:59）
     */
    public static Date getEndOfDay(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTime();
    }

    /**
     * 日期加减（按天数）
     */
    public static Date addDays(Date date, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    /**
     * 日期加减（按月数）
     */
    public static Date addMonths(Date date, int months) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.MONTH, months);
        return calendar.getTime();
    }

    /**
     * 日期加减（按年数）
     */
    public static Date addYears(Date date, int years) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.YEAR, years);
        return calendar.getTime();
    }

    /**
     * 计算两个日期之间的天数差（精确计算，考虑时间部分）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 天数差（可为负数）
     */
    public static long calculateDaysBetween(Date startDate, Date endDate) {
        long diffInMillis = endDate.getTime() - startDate.getTime();
        return TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * 计算两个日期之间的自然天数差（忽略时间部分）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 自然天数差（可为负数）
     */
    public static long calculateCalendarDaysBetween(Date startDate, Date endDate) {
        // 去除时间部分，只比较日期
        long start = removeTime(startDate).getTime();
        long end = removeTime(endDate).getTime();
        long diffInMillis = end - start;
        return TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * 计算两个日期之间的绝对天数差（总是返回正数）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 绝对天数差
     */
    public static long calculateAbsoluteDaysBetween(Date startDate, Date endDate) {
        return Math.abs(calculateCalendarDaysBetween(startDate, endDate));
    }

    /**
     * 去除Date对象的时间部分（保留日期部分）
     */
    private static Date removeTime(Date date) {
        if (date == null) {
            return null;
        }
        return TimeUtil.getStartOfDay(date);
    }

    /**
     * 日期加法（增加指定天数）
     * @param date 基准日期
     * @param days 要增加的天数（可为负数）
     * @return 计算后的新日期
     */
    public static Date addDays(Date date, long days) {
        return calculateDate(date, days);
    }

    /**
     * 日期减法（减少指定天数）
     * @param date 基准日期
     * @param days 要减少的天数（可为负数）
     * @return 计算后的新日期
     */
    public static Date subtractDays(Date date, long days) {
        return calculateDate(date, -days);
    }

    /**
     * 核心计算方法
     */
    private static Date calculateDate(Date date, long days) {
        if (date == null) {
            return null;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);

        // 处理long型天数（支持大数值）
        int daysToAdd = (int) days;
        long extraDays = days - daysToAdd;

        // 添加整数部分
        calendar.add(Calendar.DAY_OF_MONTH, daysToAdd);

        // 处理long值超出int范围的情况
        if (extraDays != 0) {
            long millisToAdd = extraDays * 24 * 60 * 60 * 1000;
            calendar.setTimeInMillis(calendar.getTimeInMillis() + millisToAdd);
        }

        return calendar.getTime();
    }

    /**
     * 计算同比、环比数据
     *
     * @param current 本期数
     * @param last    上期数
     * @return 百分比
     */
    public static BigDecimal compareCalculation(BigDecimal current, BigDecimal last) {
        if (Objects.isNull(last) || BigDecimal.ZERO.compareTo(last) == 0) {
            return null;
        }
        BigDecimal subtract = current.subtract(last);
        return subtract.divide(last, 2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    /**
     * 日期加减（通用方法）
     * @param date 基准日期
     * @param days 要加减的天数（正数为加，负数为减）
     * @return 计算后的新日期
     */
    public static Date plusDays(Date date, long days) {
        return calculateDate(date, days);
    }

    // 测试用例
    public static void main(String[] args) throws ParseException {
        Date now = new Date();
        System.out.println("当前时间: " + format(now));

        Date yoyDate = getYearOverYearDate(now);
        System.out.println("同比日期: " + format(yoyDate));

        Date momDate = getMonthOverMonthDate(now);
        System.out.println("环比日期: " + format(momDate));

        // 测试闰年
        Date leapDay = parse("2020-02-29", DATE_PATTERN);
        System.out.println("闰日同比: " + format(getYearOverYearDate(leapDay), DATE_PATTERN));

        // 测试月末
        Date monthEnd = parse("2025-01-10", DATE_PATTERN);
        System.out.println("2025年1月10日环比: " + format(getMonthOverMonthDate(monthEnd), DATE_PATTERN));


    }


}
