package com.huake.erp.common.tools.util;

import cn.hutool.core.date.ChineseDate;

import java.time.LocalDate;

/**
 * 对远程已公布的放假日期判定节日或连休休息日。
 *
 * @author lwk
 * @since 2026-11-06
 */
public final class HolidayDateUtil {

    private HolidayDateUtil() {
    }

    /**
     * 按约定日期规则识别节日，不推算放假安排或调休上班日。
     *
     * @param date 北京时间的公历业务日期
     * @return 是否为节日；未命中的已公布放假日期为休息日
     */
    public static boolean isFestival(LocalDate date) {
        int month = date.getMonthValue();
        int day = date.getDayOfMonth();
        // 清明按本系统约定固定为公历4月5日，仅用于无有效wage时的日期兜底。
        if ((month == 1 && day == 1) || (month == 4 && day == 5)
                || (month == 5 && day <= 2) || (month == 10 && day <= 3)) {
            return true;
        }
        ChineseDate chinese = new ChineseDate(date);
        if (!chinese.isLeapMonth() && ((chinese.getMonth() == 1 && chinese.getDay() <= 3)
                || (chinese.getMonth() == 5 && chinese.getDay() == 5)
                || (chinese.getMonth() == 8 && chinese.getDay() == 15))) {
            return true;
        }
        // 除夕可能是腊月二十九或三十，以次日为正月初一判定。
        ChineseDate next = new ChineseDate(date.plusDays(1));
        return !next.isLeapMonth() && next.getMonth() == 1 && next.getDay() == 1;
    }
}
