package com.huake.erp.co.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;

/**
 * 会议时间段枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Getter
@AllArgsConstructor
public enum CoConferenceTimeEnum {
    /**
     * 上午
     */
    AM_HALF_PAST_ZERO(1, "00:00-00:30", "23:50:00", "00:00:00", "00:30:00"),
    AM_ONE_CLOCK(2, "00:30-01:00", "00:20:00", "00:30:00", "01:00:00"),
    AM_HALF_PAST_ONE(3, "01:00-01:30", "00:50:00", "01:00:00", "01:30:00"),
    AM_TWO_CLOCK(4, "01:30-02:00", "01:20:00", "01:30:00", "02:00:00"),
    AM_HALF_PAST_TWO(5, "02:00-02:30", "01:50:00", "02:00:00", "02:30:00"),
    AM_THREE_CLOCK(6, "02:30-03:00", "02:20:00", "02:30:00", "03:00:00"),
    AM_HALF_PAST_THREE(7, "03:00-03:30", "02:50:00", "03:00:00", "03:30:00"),
    AM_FOUR_CLOCK(8, "03:30-04:00", "03:20:00", "03:30:00", "04:00:00"),
    AM_HALF_PAST_FOUR(9, "04:00-04:30", "03:50:00", "04:00:00", "04:30:00"),
    AM_FIVE_CLOCK(10, "04:30-05:00", "04:20:00", "04:30:00", "05:00:00"),
    AM_HALF_PAST_FIVE(11, "05:00-05:30", "04:50:00", "05:00:00", "05:30:00"),
    AM_SIX_CLOCK(12, "05:30-06:00", "05:20:00", "05:30:00", "06:00:00"),
    AM_HALF_PAST_SIX(13, "06:00-06:30", "05:50:00", "06:00:00", "06:30:00"),
    AM_SEVEN_CLOCK(14, "06:30-07:00", "06:20:00", "06:30:00", "07:00:00"),
    AM_HALF_PAST_SEVEN(15, "07:00-07:30", "06:50:00", "07:00:00", "07:30:00"),
    AM_EIGHT_CLOCK(16, "07:30-08:00", "07:20:00", "07:30:00", "08:00:00"),
    AM_HALF_PAST_EIGHT(17, "08:00-08:30", "07:50:00", "08:00:00", "08:30:00"),
    AM_NINE_CLOCK(18, "08:30-09:00", "08:20:00", "08:30:00", "09:00:00"),
    AM_HALF_PAST_NINE(19, "09:00-09:30", "08:50:00", "09:00:00", "09:30:00"),
    AM_TEN_CLOCK(20, "09:30-10:00", "09:20:00", "09:30:00", "10:00:00"),
    AM_TEN_THIRTY(21, "10:00-10:30", "09:50:00", "10:00:00", "10:30:00"),
    AM_ELEVEN_CLOCK(22, "10:30-11:00", "10:20:00", "10:30:00", "11:00:00"),
    AM_HALF_PAST_ELEVEN(23, "11:00-11:30", "10:50:00", "11:00:00", "11:30:00"),
    AM_TWELVE_CLOCK(24, "11:30-12:00", "11:20:00", "11:30:00", "12:00:00"),
    AM_HALF_PAST_TWELVE(25, "12:00-12:30", "11:50:00", "12:00:00", "12:30:00"),
    /**
     * 下午
     */
    PM_ONE_CLOCK(26, "12:30-13:00", "12:20:00", "12:30:00", "13:00:00"),
    PM_HALF_PAST_ONE(27, "13:00-13:30", "12:50:00", "13:00:00", "13:30:00"),
    PM_TWO_CLOCK(28, "13:30-14:00", "13:20:00", "13:30:00", "14:00:00"),
    PM_HALF_PAST_TWO(29, "14:00-14:30", "13:50:00", "14:00:00", "14:30:00"),
    PM_THREE_CLOCK(30, "14:30-15:00", "14:20:00", "14:30:00", "15:00:00"),
    PM_HALF_PAST_THREE(31, "15:00-15:30", "14:50:00", "15:00:00", "15:30:00"),
    PM_FOUR_CLOCK(32, "15:30-16:00", "15:20:00", "15:30:00", "16:00:00"),
    PM_HALF_PAST_FOUR(33, "16:00-16:30", "15:50:00", "16:00:00", "16:30:00"),
    PM_FIVE_CLOCK(34, "16:30-17:00", "16:20:00", "16:30:00", "17:00:00"),
    PM_HALF_PAST_FIVE(35, "17:00-17:30", "16:50:00", "17:00:00", "17:30:00"),
    PM_SIX_CLOCK(36, "17:30-18:00", "17:20:00", "17:30:00", "18:00:00"),
    PM_HALF_PAST_SIX(37, "18:00-18:30", "17:50:00", "18:00:00", "18:30:00"),
    PM_SEVEN_CLOCK(38, "18:30-19:00", "18:20:00", "18:30:00", "19:00:00"),
    PM_HALF_PAST_SEVEN(39, "19:00-19:30", "18:50:00", "19:00:00", "19:30:00"),
    PM_EIGHT_CLOCK(40, "19:30-20:00", "19:20:00", "19:30:00", "20:00:00"),
    PM_HALF_PAST_EIGHT(41, "20:00-20:30", "19:50:00", "20:00:00", "20:30:00"),
    PM_NINE_CLOCK(42, "20:30-21:00", "20:20:00", "20:30:00", "21:00:00"),
    PM_HALF_PAST_NINE(43, "21:00-21:30", "20:50:00", "21:00:00", "21:30:00"),
    PM_TEN_CLOCK(44, "21:30-22:00", "21:20:00", "21:30:00", "22:00:00"),
    PM_HALF_PAST_TEN(45, "22:00-22:30", "21:50:00", "22:00:00", "22:30:00"),
    PM_ELEVEN_CLOCK(46, "22:30-23:00", "22:20:00", "22:30:00", "23:00:00"),
    PM_HALF_PAST_ELEVEN(47, "23:00-23:30", "22:50:00", "23:00:00", "23:30:00"),
    PM_TWELVE_CLOCK(48, "23:30-23:59", "23:20:00", "23:30:00", "23:59:59");


    private final Integer val;

    private final String desc;

    /**
     * 最早可开始时间
     */
    private final String earliest;

    private final String startTime;

    private final String endTime;

    /**
     * 获取预约开始时间 年月日时分秒
     *
     * @param date 年月日
     * @param val  类型值
     * @return yyyy-MM-dd HH-mm-ss
     */
    public static Date getAppointmentStartTime(Date date, Integer val) {
        String hms = getStartTimeByVal(val);
        if (CharSequenceUtil.isNotBlank(hms)) {
            return timeReplacement(date, hms);
        }
        return timeReplacement(date, AM_HALF_PAST_ZERO.getStartTime());
    }

    /**
     * 获取预约结束时间 年月日时分秒
     *
     * @param date 年月日
     * @param val  类型值
     * @return yyyy-MM-dd HH-mm-ss
     */
    public static Date getAppointmentEndTime(Date date, Integer val) {
        String hms = getEndTimeByVal(val);
        if (CharSequenceUtil.isNotBlank(hms)) {
            return timeReplacement(date, hms);
        }
        return timeReplacement(date, PM_TWELVE_CLOCK.getEndTime());
    }

    /**
     * 替换入参Date中的时分秒为传入的时分秒
     *
     * @param date 时间 yyyy-MM-dd HH:mm:ss
     * @param hms  HH:mm:ss
     * @return date
     */
    public static Date timeReplacement(Date date, String hms) {
        // 解析字符串为LocalTime
        LocalTime newTime = LocalTime.parse(hms, DateTimeFormatter.ofPattern("HH:mm:ss"));

        // 提取原Date对象的日期部分
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1; // 加1以得到正确的月份
        int dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH);

        // 合并新的时分秒和原始日期
        LocalDateTime newDateTime = LocalDateTime.of(year,
                month, dayOfMonth, newTime.getHour(), newTime.getMinute(), newTime.getSecond());

        // 转换回Date类型
        ZonedDateTime zonedDateTime = newDateTime.atZone(ZoneId.systemDefault());
        return Date.from(zonedDateTime.toInstant());
    }

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceTimeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

    public static String getEarliestByVal(Integer val) {
        for (CoConferenceTimeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.earliest;
            }
        }
        return null;
    }

    public static String getStartTimeNoSecByVal(Integer val) {
        for (CoConferenceTimeEnum e : values()) {
            if (e.val.equals(val)) {
                String[] time = e.startTime.split("-");
                return time[0];
            }
        }
        return null;
    }

    public static String getStartTimeByVal(Integer val) {
        for (CoConferenceTimeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.startTime;
            }
        }
        return null;
    }

    public static String getEndTimeByVal(Integer val) {
        for (CoConferenceTimeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.endTime;
            }
        }
        return null;
    }

}
