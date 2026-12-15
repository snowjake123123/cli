package com.huake.erp.business.service.inq;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

/**
 * 询价业务字段规范化比较，排序对象字段并保留显式空值。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
public final class InqInquiryRequestCodec {

    private InqInquiryRequestCodec() {
    }

    /**
     * 输出稳定 JSON，数值按十进制值比较，空值与缺失值不合并。
     *
     * @param value 待规范化数据
     * @return 稳定序列化内容
     */
    public static String canonical(Object value) {
        return JSON.toJSONString(normalize(value), JSONWriter.Feature.WriteNulls);
    }

    private static Object normalize(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new TreeMap<>();
            map.forEach((key, item) -> {
                Object normalized = normalize(item);
                // changedFields 表示集合；客户端集合迭代顺序不能改变字段比较结果。
                if ("changedFields".equals(key.toString()) && item instanceof Collection<?> fields) {
                    normalized = fields.stream().map(field -> field == null ? null : field.toString())
                            .sorted(Comparator.nullsFirst(Comparator.naturalOrder())).toList();
                }
                sorted.put(key.toString(), normalized);
            });
            return sorted;
        }
        if (value instanceof Collection<?> values) {
            return values.stream().map(InqInquiryRequestCodec::normalize).toList();
        }
        if (value instanceof BigDecimal number) {
            return number.stripTrailingZeros();
        }
        return value;
    }
}
