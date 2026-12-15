package com.huake.base.user;

import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;

import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * DateUtilTest
 *
 * @author xiaokang
 * @since 2023-08-03
 */
public class DateUtilTest {

    public static void main(String[] args) {
        Date startTime = new Date();
        DateTime endTime = DateUtil.offsetDay(startTime, 3);
        DateTime endTime3 = DateUtil.parse("2023-08-05 16:00:00");
        DateTime endTime4 = DateUtil.parse("2023-08-12 13:00:00");

        System.out.println(DateUtil.between(endTime4, endTime3, DateUnit.DAY));
        DateTime endTime2 = DateUtil.offsetMinute(startTime, 3);
        List<DateTime> dateTimes = DateUtil.rangeToList(endTime3, endTime4, DateField.DAY_OF_YEAR);
        List<DateTime> dateTimes2 = DateUtil.rangeToList(startTime, endTime, DateField.WEEK_OF_MONTH);
        List<DateTime> dateTimes3 = DateUtil.rangeToList(startTime, endTime, DateField.MONTH);
        List<DateTime> dateTimes4 = DateUtil.rangeToList(startTime, endTime, DateField.YEAR);

        DateUtil.convertTimeZone(new Date(), ZoneId.of(""));


        System.out.println(calcRemindTime(new DateTime(startTime), endTime2));

    }

    private static DateTime calcRemindTime(DateTime executeTime, DateTime remindTime) {
        return DateUtil.parse(executeTime.toString(DatePattern.NORM_DATE_PATTERN)
                + " " + remindTime.toString(DatePattern.NORM_TIME_PATTERN), DatePattern.NORM_DATETIME_PATTERN);
    }


}
