package com.huake.erp.common.tools.util;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import static com.huake.erp.model.base.constants.CharacterConstants.MINUS_SIGN;

public final class TimeUtil {

    public static final String YYYYMM_FORMAT = "YYYYMM";
    public static final String YYYY_MM_FORMAT = "yyyy-MM";
    public static final String YYYY_FORMAT = "YYYYMMDD";
    public static final String YYYY_M = "yyyyM";

    /**
     * 当年第一天
     */
    public static Date getFirstDayOfYear(Date date) {
        Calendar calendar = Calendar.getInstance(); // 获取当前日期的Calendar实例
        calendar.setTime(date); // 设置为输入的日期
        calendar.set(Calendar.MONTH, Calendar.JANUARY); // 设置为1月
        calendar.set(Calendar.DAY_OF_MONTH, 1); // 设置为1号
        calendar.set(Calendar.HOUR_OF_DAY, 0); // 设置小时为0
        calendar.set(Calendar.MINUTE, 0); // 设置分钟为0
        calendar.set(Calendar.SECOND, 0); // 设置秒为0
        calendar.set(Calendar.MILLISECOND, 0); // 设置毫秒为0
        return calendar.getTime(); // 返回当前日期所在年份的1月1日的Date对象
    }

    /**
     * 当季度第一天
     */
    public static Date getFirstDayOfQuarter(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        // 设置为当前月的第一天
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        // 设置为当前季度的第一个月
        calendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH) / 3 * 3);
        // 返回季度第一天的Date对象
        return calendar.getTime();
    }

    /**
     * 当月第一天
     */

    public static Date getFirstDayOfMonth(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    /**
     * 当周第一天
     */

    public static Date getFirstDayOfWeek(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        // 获得当前日期是一个星期的第几天
        int dayWeek = cal.get(Calendar.DAY_OF_WEEK);
        if (Calendar.SUNDAY == dayWeek) {
            //星期天向前减一天即得到上一周
            cal.add(Calendar.DAY_OF_MONTH, -1);
        }
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        return cal.getTime();
    }

    public static Date getNextWorkday(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        do {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        } while (calendar.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                || calendar.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY);
        return calendar.getTime();
    }


    public static Date getStartOfDay(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        return calendar.getTime();
    }

    public static Date getEndOfDay(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.HOUR_OF_DAY, 24);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 0);

        return calendar.getTime();
    }

    /**
     * 距离晚上24点还有多长时间
     *
     * @param date 日期
     * @return 多长时间过期
     */
    public static Long secondsToMidnight(Date date) {
        Date endOfDay = DateUtil.endOfDay(date);
        return DateUtil.between(date, endOfDay, DateUnit.SECOND);
    }

    public static Date yearAndMonthToDate(Integer year, Integer month) {
        SimpleDateFormat sdf = new SimpleDateFormat(YYYY_MM_FORMAT);
        try {
            return sdf.parse(year + MINUS_SIGN + month);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String dateToString(Date time) {
        return DateTimeFormatter.ofPattern(YYYY_M)
                .format(time.toInstant().atZone(ZoneId.systemDefault()));
    }

    private TimeUtil() {
    }
}
