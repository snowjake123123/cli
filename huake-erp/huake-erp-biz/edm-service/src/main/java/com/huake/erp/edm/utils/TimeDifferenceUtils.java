package com.huake.erp.edm.utils;

import java.time.Duration;
import java.time.Instant;


/**
 * 时间工具类
 *
 * @author xiaokang
 * @since 2024-09-09
 */
public class TimeDifferenceUtils {

    // 24 * 60 * 60 = 86400
    private static final long ONE_DAY_MILLIONS = 86400;

    // 60 * 60 = 3600
    private static final long ONE_HOURS_MILLIONS = 3600;

    /**
     * 计算两个时间戳之间的差异，并以适当的格式输出。
     *
     * @param timestamp1 第一个时间戳（单位：毫秒）
     * @param timestamp2 第二个时间戳（单位：毫秒）
     * @return 一个字符串，包含时间差的天数、小时数和分钟数
     */
    public static String calculateTimeDifference(long timestamp1, long timestamp2) {
        // 将时间戳转换为Instant对象
        Instant instant1 = Instant.ofEpochMilli(timestamp1);
        Instant instant2 = Instant.ofEpochMilli(timestamp2);

        // 计算两个时间戳之间的差异
        Duration duration = Duration.between(instant1, instant2);

        // 获取差异的总秒数
        long secondsDifference = duration.getSeconds();

        // 计算天数
        long days = secondsDifference / (ONE_DAY_MILLIONS);
        secondsDifference %= (ONE_DAY_MILLIONS);

        // 计算小时数
        long hours = secondsDifference / (ONE_HOURS_MILLIONS);
        secondsDifference %= (ONE_HOURS_MILLIONS);

        // 计算分钟数
        long minutes = secondsDifference / 60;

        // 构建结果字符串
        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("天 ");
        }
        if (hours > 0 || days > 0) {
            sb.append(hours).append("小时 ");
        }
        sb.append(minutes).append("分钟");

        return sb.toString();
    }

    public static void main(String[] args) {
        // 示例时间戳1
        long timestamp1 = 1630000002231L; // 这是一个示例时间戳，你需要替换为实际的时间戳
        // 示例时间戳2
        long timestamp2 = 1670086400000L; // 这也是一个示例时间戳，你需要替换为实际的时间戳

        // 计算时间差
        String timeDifference = calculateTimeDifference(timestamp1, timestamp2);

        // 输出结果
        System.out.println("两个时间戳之间相差: " + timeDifference);
    }
}
