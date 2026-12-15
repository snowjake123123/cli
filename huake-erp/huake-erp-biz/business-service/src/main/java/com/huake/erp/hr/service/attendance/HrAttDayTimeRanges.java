package com.huake.erp.hr.service.attendance;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 考勤业务日工作区间与覆盖区间的纯内存运算。
 *
 * @author lwk
 * @since 2026-10-13
 */
public final class HrAttDayTimeRanges {
    private HrAttDayTimeRanges() {
    }

    /**
     * 还原班次工作区间，并扣除不计工时的休息段。
     *
     * @param day      业务日期
     * @param segments 工作段
     * @param rests    休息段
     * @return 扣休后的不重叠区间
     */
    public static List<Date[]> work(Date day, List<HrAttShiftSegment> segments, List<HrAttShiftRest> rests) {
        return work(day, segments, rests, 0);
    }

    /**
     * 按实际使用的晚到或早到额度调整工作区间两端，休息仍按原班次时刻扣除。
     *
     * @param day 业务日期
     * @param segments 工作段
     * @param rests 休息段
     * @param offsetMinutes 首尾工作边界的平移分钟，可为负数
     * @return 扣休后的工作区间
     */
    static List<Date[]> work(Date day, List<HrAttShiftSegment> segments, List<HrAttShiftRest> rests, int offsetMinutes) {
        List<Date[]> work = new ArrayList<>();
        for (HrAttShiftSegment segment : segments) {
            if (segment.getOnTime() != null && segment.getOffTime() != null) {
                work.add(new Date[]{at(day, segment.getOnTime(), false),
                        at(day, segment.getOffTime(), Integer.valueOf(1).equals(segment.getOffNextDayFlag()))});
            }
        }
        List<Date[]> breaks = new ArrayList<>();
        for (HrAttShiftRest rest : rests) {
            if (!Integer.valueOf(1).equals(rest.getCountWorkFlag())
                    && rest.getStartTime() != null && rest.getEndTime() != null) {
                Date from = at(day, rest.getStartTime(), false);
                Date to = at(day, rest.getEndTime(), Integer.valueOf(1).equals(rest.getEndNextDayFlag()));
                // 跨日班次中凌晨开始的休息段归到次日。
                Date nextFrom = HrAttBusinessDate.offsetDays(from, 1);
                Date nextTo = Integer.valueOf(1).equals(rest.getEndNextDayFlag()) ? to : HrAttBusinessDate.offsetDays(to, 1);
                boolean sameDay = to.after(from) && work.stream().anyMatch(range -> !from.before(range[0]) && !to.after(range[1]));
                boolean nextDay = !sameDay && work.stream().anyMatch(range ->
                        from.before(range[0]) && !nextFrom.before(range[0]) && !nextTo.after(range[1]) && nextTo.after(nextFrom));
                breaks.add(new Date[]{nextDay ? nextFrom : from, nextDay ? nextTo : to});
            }
        }
        if (offsetMinutes != 0 && !work.isEmpty()) {
            Date[] first = work.stream().min(Comparator.comparing(range -> range[0])).orElseThrow();
            Date[] last = work.stream().max(Comparator.comparing(range -> range[1])).orElseThrow();
            first[0] = DateUtil.offsetMinute(first[0], offsetMinutes);
            last[1] = DateUtil.offsetMinute(last[1], offsetMinutes);
        }
        return subtract(union(work), breaks);
    }

    /**
     * 合并重叠和相邻区间。
     *
     * @param ranges 原区间
     * @return 新的区间集合
     */
    public static List<Date[]> union(List<Date[]> ranges) {
        List<Date[]> sorted = new ArrayList<>();
        for (Date[] range : ranges) {
            if (range[0] != null && range[1] != null && range[1].after(range[0])) {
                sorted.add(new Date[]{range[0], range[1]});
            }
        }
        sorted.sort(Comparator.comparing(range -> range[0]));
        List<Date[]> result = new ArrayList<>();
        for (Date[] range : sorted) {
            if (result.isEmpty() || range[0].after(result.get(result.size() - 1)[1])) {
                result.add(range);
            } else if (range[1].after(result.get(result.size() - 1)[1])) {
                result.get(result.size() - 1)[1] = range[1];
            }
        }
        return result;
    }

    /**
     * 求两组区间的交集。
     *
     * @param left  第一组区间
     * @param right 第二组区间
     * @return 合并后的交集
     */
    public static List<Date[]> intersect(List<Date[]> left, List<Date[]> right) {
        List<Date[]> result = new ArrayList<>();
        for (Date[] a : left) {
            for (Date[] b : right) {
                Date from = a[0].after(b[0]) ? a[0] : b[0];
                Date to = a[1].before(b[1]) ? a[1] : b[1];
                if (to.after(from)) {
                    result.add(new Date[]{from, to});
                }
            }
        }
        return union(result);
    }

    /**
     * 从原区间中减去覆盖部分。
     *
     * @param ranges 原区间
     * @param covers 待扣除区间
     * @return 剩余区间
     */
    public static List<Date[]> subtract(List<Date[]> ranges, List<Date[]> covers) {
        List<Date[]> result = union(ranges);
        for (Date[] cover : union(covers)) {
            List<Date[]> next = new ArrayList<>();
            for (Date[] range : result) {
                if (!cover[1].after(range[0]) || !cover[0].before(range[1])) {
                    next.add(range);
                    continue;
                }
                if (cover[0].after(range[0])) {
                    next.add(new Date[]{range[0], cover[0]});
                }
                if (cover[1].before(range[1])) {
                    next.add(new Date[]{cover[1], range[1]});
                }
            }
            result = next;
        }
        return result;
    }

    /**
     * 累加区间分钟数。
     *
     * @param ranges 区间集合
     * @return 不重复累计的分钟数
     */
    public static int minutes(List<Date[]> ranges) {
        return union(ranges).stream().mapToInt(range -> (int) ((range[1].getTime() - range[0].getTime()) / 60000L)).sum();
    }

    /**
     * 将时间部分附着到业务日期。
     *
     * @param day     业务日期
     * @param time    时间部分
     * @param nextDay 是否次日
     * @return 完整时间
     */
    public static Date at(Date day, Date time, boolean nextDay) {
        return HrAttBusinessDate.at(day, time, nextDay);
    }
}
