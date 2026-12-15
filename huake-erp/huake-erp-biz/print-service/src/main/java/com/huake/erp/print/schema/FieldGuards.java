package com.huake.erp.print.schema;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 一张单据里受 ERP 字段权限控制的打印字段（{@link PrintField#guard()}）：数据里的路径（相对单据根键，
 * 列表里的字段写成 列表.字段，例如 lines.amount）→ 字段权限键。按打印数据类型算一次缓存起来。
 * 路径的走法与 {@link SchemaGenerator} 一致：直接字段、{@link PrintGroup} 展开、{@link PrintList} 的元素。
 *
 * @author kian
 * @since 2026-11-11
 */
public final class FieldGuards {

    private static final Map<Class<?>, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private FieldGuards() {
    }

    /**
     * 受控字段
     *
     * @param type 单据的打印数据类型
     * @return 路径 → 字段权限键；没有受控字段时为空
     */
    public static Map<String, String> of(Class<?> type) {
        if (type == null) {
            return Map.of();
        }
        return CACHE.computeIfAbsent(type, t -> {
            Map<String, String> out = new LinkedHashMap<>();
            collect(t, null, out);
            return Collections.unmodifiableMap(out);
        });
    }

    private static void collect(Class<?> type, String base, Map<String, String> out) {
        RecordComponent[] components = type.getRecordComponents();
        if (components == null) {
            return;
        }
        for (RecordComponent c : components) {
            String path = base == null ? c.getName() : base + "." + c.getName();
            PrintField field = c.getAnnotation(PrintField.class);
            if (field != null) {
                if (!field.guard().isEmpty()) {
                    out.put(path, field.guard());
                }
            } else if (c.getAnnotation(PrintGroup.class) != null) {
                collect(c.getType(), path, out);
            } else if (c.getAnnotation(PrintList.class) != null && itemType(c) instanceof Class<?> item) {
                collect(item, path, out);
            }
        }
    }

    private static Type itemType(RecordComponent c) {
        return c.getGenericType() instanceof ParameterizedType p ? p.getActualTypeArguments()[0] : null;
    }
}
