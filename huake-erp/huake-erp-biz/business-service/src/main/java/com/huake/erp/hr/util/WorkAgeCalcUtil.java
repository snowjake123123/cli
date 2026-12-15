package com.huake.erp.hr.util;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;

import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 员工管理 司龄计算工具类
 *
 * @author jiangzc
 * @since 2026-04-03
 */
public class WorkAgeCalcUtil {


    /**
     * 根据规则计算司龄，返回：X年X个月
     *
     * @param now         当前时间
     * @param workAgeRule 计算规则
     * @param historyList 员工的任职履历
     * @return 格式化后的司龄
     */
    public static String calcWorkAge(Date now, Integer workAgeRule, List<HrEmployeeJobHistory> historyList) {
        if (CollUtil.isEmpty(historyList)) {
            return "0个月";
        }

        // 按入职时间排序
        historyList.sort(Comparator.comparing(HrEmployeeJobHistory::getEntryDate));

        if (workAgeRule == null) {
            workAgeRule = 1;
        }

        switch (workAgeRule) {
            case 1:
                // 规则1：最新一条任职记录（已离职时司龄冻结在离职日期，不再增长）
                HrEmployeeJobHistory last = historyList.get(historyList.size() - 1);
                return calcByMonthRule(last.getEntryDate(), resolveEndDate(last.getLeaveDate(), now));

            case 2:
                // 规则2：所有履历累加
                return calcTotalByMonthRule(now, historyList);

            case 3:
                // 规则3：最早入职时间（已离职时司龄冻结在最后一次离职日期，不再增长）
                HrEmployeeJobHistory latest = historyList.get(historyList.size() - 1);
                return calcByMonthRule(historyList.get(0).getEntryDate(), resolveEndDate(latest.getLeaveDate(), now));

            default:
                return "0个月";
        }
    }

    /**
     * 履历结束时间：未离职取当前时间；离职日期晚于当前时间时（防御异常数据）最多算到当前时间
     */
    private static Date resolveEndDate(Date leaveDate, Date now) {
        if (leaveDate == null || leaveDate.after(now)) {
            return now;
        }
        return leaveDate;
    }

    /**
     * 核心算法：
     * (结束日期 - 开始日期) 总天数 /31  向上取整
     * 当天 = 1个月
     */
    private static String calcByMonthRule(Date start, Date end) {
        if (start == null || end == null) {
            return "0个月";
        }

        // 1. 计算两个日期之间的 总天数（差）
        long days = calculateDays(start, end);

        // 2. 按规则计算总月数：(天数 /31) 向上取整
        long totalMonths = calculateTotalMonths(days);

        // 3. 转成年月格式
        return format(totalMonths);
    }

    /**
     * 规则2：累加所有履历的司龄
     */
    private static String calcTotalByMonthRule(Date now, List<HrEmployeeJobHistory> list) {
        long totalMonths = 0;

        for (HrEmployeeJobHistory h : list) {
            Date start = h.getEntryDate();
            if (start == null) {
                continue;
            }
            Date end = resolveEndDate(h.getLeaveDate(), now);

            long days = calculateDays(start, end);
            totalMonths += calculateTotalMonths(days);
        }

        return format(totalMonths);
    }

    // ===================== 工具方法 =====================

    /**
     * 计算两个日期之间相差天数（含当天）
     * 当天入职：返回 0
     * 入职第二天：返回1
     */
    private static long calculateDays(Date start, Date end) {
        Calendar c1 = Calendar.getInstance();
        Calendar c2 = Calendar.getInstance();
        c1.setTime(start);
        c2.setTime(end);

        // 清除时分秒，只算日期差
        c1.set(Calendar.HOUR_OF_DAY, 0);
        c1.set(Calendar.MINUTE, 0);
        c1.set(Calendar.SECOND, 0);
        c1.set(Calendar.MILLISECOND, 0);

        c2.set(Calendar.HOUR_OF_DAY, 0);
        c2.set(Calendar.MINUTE, 0);
        c2.set(Calendar.SECOND, 0);
        c2.set(Calendar.MILLISECOND, 0);

        long startTime = c1.getTimeInMillis();
        long endTime = c2.getTimeInMillis();

        // 相差天数
        return (endTime - startTime) / (1000 * 60 * 60 * 24) + 1;
    }

    /**
     * 按 31天=1个月 向上取整
     * 0天  → 1个月
     * 31天 → 1个月
     * 32天 → 2个月
     */
    private static long calculateTotalMonths(long days) {
        if (days < 0) {
            return 0;
        }
        // 大于0天，向上取整公式：(days + 31 -1) /31
        return (days + 30) / 31;
    }

    /**
     * 总月数 → X年X个月
     */
    private static String format(long totalMonths) {
        if (totalMonths <= 0) {
            return "0个月";
        }

        long year = totalMonths / 12;
        long month = totalMonths % 12;

        if (year <= 0) {
            return month + "个月";
        }
        if (month <= 0) {
            return year + "年";
        }
        return year + "年" + month + "个月";
    }
}
