package com.huake.erp.hr.service.attendance.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Date;

/**
 * 考勤业务日期边界工具。
 *
 * <p>业务时区固定 {@code Asia/Shanghai}，不随 JVM、容器或部署环境变化。方案 §3.0.1
 * 要求所有考勤业务日期（日界、次日零点、快照日期解析、特殊日期比对、消息业务日期）
 * 统一经由此处，禁止直接调用 {@code DateUtil.beginOfDay/offsetDay} 或依赖默认时区。</p>
 *
 * <p>两条边界必须区分清楚：</p>
 * <ul>
 *     <li><b>SQL DATE 列</b>（业务日期、生效业务日、特殊日期）按 {@link LocalDate} 值
 *         绑定与比较，不先转成默认时区下的时间戳再截日；</li>
 *     <li><b>真实时刻列</b>（班次时刻、打卡时间、跨日边界）保留完整时间语义，
 *         只在需要取业务日时经 {@link #of(Date)} 转换。</li>
 * </ul>
 *
 * <p>本工具无状态、不查库、不引入日期框架。</p>
 *
 * @author lwk
 * @since 2026-10-15
 */
public final class HrAttBusinessDate {

    /**
     * 考勤业务时区，固定不配置。
     */
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 纯业务日期文本格式，消息与 JSON 往返统一使用，不携带伪零点时间戳。
     */
    public static final DateTimeFormatter DATE_TEXT = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private HrAttBusinessDate() {
    }

    /**
     * 瞬时时间转业务日期。
     *
     * @param moment 瞬时时间，为空返回 {@code null}
     * @return 该瞬时在上海时区所属的业务日期
     */
    public static LocalDate of(Date moment) {
        if (moment instanceof java.sql.Date) {
            // SQL DATE 是纯日期，不允许调用其 toInstant 或再次按时区截日。
            return ((java.sql.Date) moment).toLocalDate();
        }
        return moment == null ? null : of(moment.toInstant());
    }

    /**
     * 瞬时时间转业务日期。
     *
     * @param moment 瞬时时间，为空返回 {@code null}
     * @return 该瞬时在上海时区所属的业务日期
     */
    public static LocalDate of(Instant moment) {
        return moment == null ? null : LocalDateTime.ofInstant(moment, ZONE).toLocalDate();
    }

    /**
     * 解析纯业务日期文本。
     *
     * @param text {@code yyyy-MM-dd} 文本，允许为空
     * @return 业务日期；空文本返回 {@code null}
     * @throws java.time.format.DateTimeParseException 日期格式或日期值非法
     */
    public static LocalDate parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return LocalDate.parse(text.trim(), DATE_TEXT);
    }

    /**
     * 取业务日的起点时刻（上海时区零点）。
     *
     * <p>立即生效的 {@code effective_time} 保留真实保存时点，不使用本方法。</p>
     *
     * @param day 业务日期
     * @return 该业务日的零点时刻；日期为空返回 {@code null}
     */
    public static Date startOfDay(LocalDate day) {
        return day == null ? null : toDate(day.atStartOfDay(ZONE).toLocalDateTime());
    }

    /**
     * 取次日零点，供次日生效的 {@code effective_time} 使用。
     *
     * @param day 业务日期
     * @return 次日零点时刻；日期为空返回 {@code null}
     */
    public static Date startOfNextDay(LocalDate day) {
        return day == null ? null : startOfDay(day.plusDays(1));
    }

    /**
     * 取业务日的终点时刻，用于「不晚于某业务日」这类上界比较。
     *
     * @param day 业务日期
     * @return 该业务日的最后一刻；日期为空返回 {@code null}
     */
    public static Date endOfDay(LocalDate day) {
        return day == null ? null
                : toDate(day.plusDays(1).atStartOfDay(ZONE).minusNanos(1_000_000).toLocalDateTime());
    }

    /**
     * 判断瞬时时间是否已落在业务日当天。
     *
     * @param left 第一个瞬时时间或 SQL 日期
     * @param right 第二个瞬时时间或 SQL 日期
     * @return 同一天返回 {@code true}
     */
    public static boolean isSameDay(Date left, Date right) {
        if (left == null || right == null) {
            return false;
        }
        return of(left).equals(of(right));
    }

    /**
     * 序列化为纯业务日期文本。
     *
     * @param day 业务日期
     * @return {@code yyyy-MM-dd} 文本；日期为空返回 {@code null}
     */
    public static String text(LocalDate day) {
        return day == null ? null : day.format(DATE_TEXT);
    }

    /**
     * 把上海时区的本地日期时间转成瞬时。
     *
     * @param localTime 本地日期时间
     * @return 瞬时时间；入参为空返回 {@code null}
     */
    public static Date toDate(LocalDateTime localTime) {
        return localTime == null ? null : Date.from(localTime.atZone(ZONE).toInstant());
    }

    /**
     * 把瞬时转成上海时区的本地日期时间。
     *
     * @param moment 瞬时时间
     * @return 本地日期时间；入参为空返回 {@code null}
     */
    public static LocalDateTime localDateTime(Date moment) {
        return moment == null ? null : LocalDateTime.ofInstant(moment.toInstant(), ZONE);
    }

    /**
     * 组合SQL日期与本地班次时刻，跨日仅在业务日期上加一天。
     *
     * @param day 业务日期
     * @param time 班次时刻载体
     * @param nextDay 是否次日
     * @return 上海计划瞬时
     */
    public static Date at(Date day, Date time, boolean nextDay) {
        if (day == null || time == null) {
            return null;
        }
        LocalTime clock = time instanceof java.sql.Time ? ((java.sql.Time) time).toLocalTime()
                : localDateTime(time).toLocalTime();
        return toDate(of(day).plusDays(nextDay ? 1 : 0).atTime(clock));
    }

    /**
     * 按上海日期平移时刻，不使用JVM默认日历。
     *
     * @param time 原时刻
     * @param days 日期偏移
     * @return 平移后时刻
     */
    public static Date offsetDays(Date time, long days) {
        return time == null ? null : toDate(localDateTime(time).plusDays(days));
    }
}
