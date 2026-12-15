package com.huake.erp.crm.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.i18n.I18nParam;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;

/**
 * 日期转换
 *
 * @author heyangyang
 * @since 2026-03-26
 */

@Slf4j
public class DateEsConvertUtils {

    /**
     * 类型转换数据
     *
     * @param timestampObj 时间信息
     * @return 时间信息
     */
    public static Date toDate(Object timestampObj) {
        if (timestampObj == null) {
            return null;
        }

        // 如果是 Number 类型（时间戳）
        if (timestampObj instanceof Number) {
            long timestamp = ((Number) timestampObj).longValue();
            return timestamp == 0 ? null : new Date(timestamp * 1000);
        }

        // 如果是 String 类型
        if (timestampObj instanceof String timestampStr) {
            if (StrUtil.isEmpty(timestampStr)) {
                return null;
            }
            try {
                // 尝试解析为数字字符串
                long timestamp = Long.parseLong(timestampStr);
                return timestamp == 0 ? null : new Date(timestamp * 1000);
            } catch (NumberFormatException e) {
                // 如果不是数字，尝试解析为日期字符串（支持 ISO 8601 格式，如：2026-02-06T09:39:48.000Z）
                try {
                    // Hutool 的 parse 方法会自动识别 ISO 8601 格式并处理时区
                    // 'Z' 表示 UTC 时间，parse 方法会将其转换为本地时间（UTC+8）
                    return DateUtil.parse(timestampStr).toJdkDate();
                } catch (Exception ex) {
                    log.error("es转换日期错误：", e);
                    return null;
                }
            }
        }

        return null;
    }

    /**
     * 类型转换数据
     *
     * @param followedUpReasonI18n 时间信息
     * @return 时间信息
     */
    public static I18nParam toI18nParam(Object followedUpReasonI18n) {
        if (followedUpReasonI18n == null) {
            return null;
        }

        // 如果是 String 类型
        if (followedUpReasonI18n instanceof String followedUpReasonI18nStr) {

            if (JSON.isValid(followedUpReasonI18nStr)) {
                try {
                    return JSON.parseObject(followedUpReasonI18nStr, I18nParam.class);
                } catch (Exception e) {
                    log.error("es转换待跟进原因错误：", e);
                    return null;
                }
            }
        }
        return null;
    }

    public static String toString(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }
}
