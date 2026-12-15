package com.huake.erp.model.system.util;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * 时间指纹生成器
 * <p>
 * 生成时间指纹 (6位Base36)
 */
public class TimeFingerprintGenerator {
    // 基准时间点 (2000-01-01 00:00:00 UTC)
    private static final Instant EPOCH = Instant.parse("2000-01-01T00:00:00Z");
    private static final String TIMEZONE = "Asia/Shanghai";
    // Base36字符集 (0-9, A-Z)
    private static final char[] BASE36_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 生成时间指纹 (6位Base36)
     *
     * @param timestamp 时间戳 (毫秒，UTC时区)
     * @return 6位Base36时间指纹
     */
    public static String generate(long timestamp) {
        Instant inputInstant = Instant.ofEpochMilli(timestamp);
        return generateFromInstant(inputInstant);
    }

    /**
     * 生成时间指纹 (6位Base36)
     *
     * @param dateTime 日期时间字符串 (格式: yyyy-MM-dd HH:mm:ss)
     * @return 6位Base36时间指纹
     */
    public static String generate(String dateTime) {
        // 解析到指定时区的ZonedDateTime
        ZoneId zoneId = ZoneId.of(TIMEZONE);
        ZonedDateTime zdt = LocalDateTime.parse(dateTime, FORMATTER).atZone(zoneId);

        // 转换为UTC时刻
        Instant inputInstant = zdt.toInstant();
        return generateFromInstant(inputInstant);
    }

    // 核心转换方法
    private static String generateFromInstant(Instant inputInstant) {
        // 计算与基准时间的分钟差
        long minutes = Duration.between(EPOCH, inputInstant).toMinutes();

        // 将分钟差转换为6位Base36
        char[] fingerprint = new char[6];
        for (int i = 5; i >= 0; i--) {
            int index = (int) (minutes % 36);
            fingerprint[i] = BASE36_CHARS[index];
            minutes /= 36;
        }

        return new String(fingerprint);
    }

    public static long calcDaysSince2000(Date date) {
        return Duration.between(EPOCH, date.toInstant()).toDays();
    }

    public static void main(String[] args) {
        // 示例用法 (使用系统默认时区)
        String time = "2025-06-03 16:34:00";
        String fingerprint1 = generate(time);
        System.out.println(fingerprint1);

        // 使用当前时间戳 (UTC)
        String fingerprintNow = generate(System.currentTimeMillis());
        System.out.println(fingerprintNow);

        System.out.println(calcDaysSince2000(new Date()));
    }
}