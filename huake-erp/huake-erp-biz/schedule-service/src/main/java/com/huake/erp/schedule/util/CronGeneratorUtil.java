package com.huake.erp.schedule.util;

import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * cron表达式生成工具类
 *
 * @author lwk
 * @date 2024/10/09
 */
@Slf4j
public class CronGeneratorUtil {

    public static String generateCronExpression(LocalDateTime dateTime) {
        // 将LocalDateTime转换为Cron表达式的格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("ss mm HH dd MM ? yyyy-yyyy");
        // 生成Cron表达式
        return dateTime.format(formatter);
    }

    public static String generateCronExpression(Date dateTime) {
        // 将Date转换为Cron表达式的格式
        SimpleDateFormat formatter = new SimpleDateFormat("ss mm HH dd MM ? yyyy-yyyy");
        // 生成Cron表达式
        return formatter.format(dateTime);
    }
}
