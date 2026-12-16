package com.huake.erp.model.base.agent.desens;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CLI 出口“敏感值清洗层”统一入口（GGXM-7458 DES-01）。
 *
 * <p>写操作预览、默认值、校验问题、查重提示、警告与成功结果中的字符串，统一经本类清洗后再返回；
 * 动态字段（Map）按自由文本规则清洗字符串叶子，嵌套集合与数组递归处理。规则全部委托
 * {@link AgentDataMasker}，不在调用方各自实现，避免出口口径不一致。</p>
 *
 * <p>本类只处理“返回值”，不修改业务对象、不改变写库数据。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
public final class AgentSensitiveValue {

    private AgentSensitiveValue() {
    }

    /**
     * 按明确类型清洗单个值。
     *
     * @param value 原始值
     * @param type  敏感类型；为 null 时按自由文本清洗
     * @return 清洗后的值
     */
    public static String clean(String value, AgentSensitiveType type) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return type == null ? AgentDataMasker.maskText(value) : AgentDataMasker.mask(value, type);
    }

    /**
     * 按自由文本规则清洗（备注、警告、查重说明等）。
     *
     * @param value 原始文本
     * @return 清洗后的文本
     */
    public static String cleanText(String value) {
        return AgentDataMasker.maskText(value);
    }

    /**
     * 清洗一组字符串（如校验候选值）。
     *
     * @param values 原始值列表
     * @param type   敏感类型；为 null 时按自由文本清洗
     * @return 清洗后的列表
     */
    public static List<String> cleanAll(List<String> values, AgentSensitiveType type) {
        if (values == null || values.isEmpty()) {
            return values;
        }
        List<String> cleaned = new ArrayList<>(values.size());
        for (String value : values) {
            cleaned.add(clean(value, type));
        }
        return cleaned;
    }

    /**
     * 递归清洗动态字段中的字符串值（自定义字段、预览 willWrite 等 Map）。
     *
     * @param values 原始 Map
     * @return 清洗后的新 Map（不修改入参）
     */
    public static Map<String, Object> cleanMap(Map<String, ?> values) {
        if (values == null || values.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> cleaned = new LinkedHashMap<>(values.size());
        values.forEach((key, value) -> cleaned.put(key, cleanObject(value)));
        return cleaned;
    }

    /**
     * 递归清洗任意返回值中的字符串（Map/集合/数组）。
     *
     * @param value 原始值
     * @return 清洗后的值
     */
    public static Object cleanObject(Object value) {
        if (value instanceof String text) {
            return AgentDataMasker.maskText(text);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> cleaned = new LinkedHashMap<>();
            map.forEach((key, item) -> cleaned.put(key == null ? null : String.valueOf(key), cleanObject(item)));
            return cleaned;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> cleaned = new ArrayList<>(collection.size());
            for (Object item : collection) {
                cleaned.add(cleanObject(item));
            }
            return cleaned;
        }
        if (value != null && value.getClass().isArray()) {
            int length = Array.getLength(value);
            List<Object> cleaned = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                cleaned.add(cleanObject(Array.get(value, i)));
            }
            return cleaned;
        }
        return value;
    }
}
