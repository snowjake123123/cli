package com.huake.erp.common.tools.util;

import cn.hutool.core.date.DateUtil;
import org.apache.commons.lang3.time.DateUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-18
 */
public final class DateFormatUtil {

    private DateFormatUtil() {
    }

    /**
     * 时间格式化
     */
    public static String format(Date date, String pattern) {
        LocalDateTime localDateTime = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return localDateTime.format(formatter);
    }

    /**
     * 获取 date 增加 days 天后的日期
     *
     * @param date 日期
     * @param days 增加天数
     * @return 增加后的日期
     */
    public static Date addDays(Date date, Integer days) {
        // 将Date转换为LocalDate
        LocalDate localDate = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        // 向日期添加 days 天
        LocalDate newDate = localDate.plusDays(days);

        // 如果你需要将结果转回为Date类型
        return Date.from(newDate.atStartOfDay()
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    /**
     * 获取 date 增加 days 天后的最晚日期 精确到秒
     *
     * @param date 日期
     * @param days 增加天数
     * @return 增加后的日期
     */
    public static Date addDayLatestTime(Date date, Integer days) {
        // 将java.util.Date转换为java.time.LocalDate，只保留日期部分
        Date addDays = DateUtils.addDays(date, days);
        LocalDate localDate = addDays.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        // 获取当天的最晚时间，即23:59:59
        LocalTime maxTime = LocalTime.MAX;

        // 将LocalDate和LocalTime组合成LocalDateTime
        LocalDateTime endOfDay = LocalDateTime.of(localDate, maxTime);

        // 如果你需要将LocalDateTime转换回java.util.Date
        return Date.from(endOfDay.atZone(ZoneId.systemDefault()).withHour(23).withMinute(59).withSecond(59).withNano(0).toInstant());
    }

    /**
     * 判断日期是否在今天之后
     */
    public static boolean isBeforeToday(Date date) {
        // 将Date转换为LocalDate
        LocalDate targetLocalDate = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        // 获取今天的日期
        LocalDate today = LocalDate.now();

        // 比较两个日期
        if (targetLocalDate.isBefore(today)) {
            // 目标日期在今天之前
            return Boolean.TRUE;
        }
        // 目标日期在今天或今天之后
        return Boolean.FALSE;
    }

    public static Date beginOfDay(Date date) {
        if (Objects.isNull(date)) {
            return null;
        }
        // 如果需要将 LocalDate 转换回 Date（时分秒部分为 00:00:00）
        return Date.from(date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    public static String formatSecond(Long second) {
        if (Objects.isNull(second)) {
            return "";
        }
        return format(DateUtil.date(second * 1000), "HH:mm");
    }

}
