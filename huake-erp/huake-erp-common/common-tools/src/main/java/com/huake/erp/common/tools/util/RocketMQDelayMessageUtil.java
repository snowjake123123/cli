package com.huake.erp.common.tools.util;

import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Objects;

/**
 * RocketMQ延迟消息工具类
 * 支持两种延迟方式：
 * 1. 延迟等级（适用于开源版RocketMQ）
 * 2. 延迟时间戳（适用于阿里云版RocketMQ 5.0+）
 *
 * @author heyangyang
 * @since 2025-12-16
 */
@Slf4j
public class RocketMQDelayMessageUtil {

    /**
     * RocketMQ延迟等级对应的延迟时间
     * 延迟级别: 1s 5s 10s 30s 1m 2m 3m 4m 5m 6m 7m 8m 9m 10m 20m 30m 1h 2h
     * 对应级别: 1  2  3   4   5  6  7  8  9  10 11 12 13 14  15  16  17 18
     */
    private static final long[] DELAY_TIME_MILLIS = {
            1000L,          // 1: 1s
            5000L,          // 2: 5s
            10000L,         // 3: 10s
            30000L,         // 4: 30s
            60000L,         // 5: 1m
            120000L,        // 6: 2m
            180000L,        // 7: 3m
            240000L,        // 8: 4m
            300000L,        // 9: 5m
            360000L,        // 10: 6m
            420000L,        // 11: 7m
            480000L,        // 12: 8m
            540000L,        // 13: 9m
            600000L,        // 14: 10m
            1200000L,       // 15: 20m
            1800000L,       // 16: 30m
            3600000L,       // 17: 1h
            7200000L        // 18: 2h
    };

    /**
     * 根据延迟时长（毫秒）获取最接近的延迟等级
     * 适用于开源版RocketMQ
     *
     * @param delayMillis 延迟时长（毫秒）
     * @return 延迟等级 (1-18)
     */
    public static int getDelayLevel(long delayMillis) {
        if (delayMillis <= 0) {
            return 1;
        }

        // 找到最接近的延迟等级
        int level = 1;
        long minDiff = Math.abs(delayMillis - DELAY_TIME_MILLIS[0]);

        for (int i = 1; i < DELAY_TIME_MILLIS.length; i++) {
            long diff = Math.abs(delayMillis - DELAY_TIME_MILLIS[i]);
            if (diff < minDiff) {
                minDiff = diff;
                level = i + 1;
            }
        }

        log.debug("延迟{}毫秒，对应延迟等级: {}", delayMillis, level);
        return level;
    }

    /**
     * 根据目标时间获取延迟等级
     *
     * @param delayDate 延迟时间
     * @return 延迟等级 (1-18)
     */
    public static int getDelayLevelByDate(Date delayDate) {
        if (Objects.isNull(delayDate) || delayDate.getTime() - System.currentTimeMillis() < 0) {
            return 1;
        }
        return getDelayLevel(delayDate.getTime() - System.currentTimeMillis());
    }

    /**
     * 获取延迟等级的说明文本
     *
     * @param level 延迟等级
     * @return 说明文本
     */
    public static String getDelayLevelDescription(int level) {
        String[] descriptions = {
                "1s", "5s", "10s", "30s", "1m", "2m", "3m", "4m", "5m",
                "6m", "7m", "8m", "9m", "10m", "20m", "30m", "1h", "2h"
        };

        if (level < 1 || level > descriptions.length) {
            return "未知延迟等级";
        }

        return descriptions[level - 1];
    }
}
