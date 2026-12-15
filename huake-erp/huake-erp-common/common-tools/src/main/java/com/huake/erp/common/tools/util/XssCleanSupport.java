package com.huake.erp.common.tools.util;


import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 请求体对象图的 XSS 净化（安全测试报告 VUL-09）。
 *
 * <p>在 {@code @RequestBody} 反序列化完成之后递归遍历对象图，对所有 String 字段做
 * {@link XssCleanUtils#clean(String)}。这样一次覆盖全部写接口，不需要在 19 个接口上逐个加过滤，
 * 也不会漏掉后续新增的接口。</p>
 *
 * <p>安全边界：</p>
 * <ul>
 *   <li>只遍历 {@code com.huake.erp} 包下的自有对象，不碰 JDK / 框架对象；</li>
 *   <li>深度上限 {@value #MAX_DEPTH}、节点上限 {@value #MAX_NODES}，超出即停止，避免大报文拖慢请求；</li>
 *   <li>不处理 static / final 字段；</li>
 *   <li>任何异常都吞掉并返回原对象——净化失败不能影响正常业务。</li>
 * </ul>
 *
 * @author workbuddy
 * @since 2026-11-05
 */
public final class XssCleanSupport {

    /** 递归深度上限 */
    private static final int MAX_DEPTH = 8;

    /** 单次请求最多遍历的对象/字段数 */
    private static final int MAX_NODES = 20000;

    /** 只遍历自有包下的对象 */
    private static final String OWN_PACKAGE_PREFIX = "com.huake.erp";


    /** 字段缓存，避免高频反射开销 */
    private static final Map<Class<?>, Field[]> FIELD_CACHE = new ConcurrentHashMap<>(256);

    private XssCleanSupport() {
    }

    /**
     * 净化对象图中的全部字符串字段。
     *
     * @param root 反序列化后的请求体
     * @return 净化后的对象；类型不可变时返回入参本身
     */
    public static Object clean(Object root) {
        if (root == null) {
            return null;
        }
        return cleanValue(root, 0, new int[]{0});
    }

    /**
     * 递归净化单个值。
     */
    private static Object cleanValue(Object value, int depth, int[] counter) {
        if (value == null || depth > MAX_DEPTH || ++counter[0] > MAX_NODES) {
            return value;
        }
        if (value instanceof String text) {
            return XssCleanUtils.clean(text);
        }
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean
                || value instanceof Character || value instanceof Enum) {
            return value;
        }
        if (value instanceof Map<?, ?> map) {
            return cleanMap(map, depth, counter);
        }
        if (value instanceof List<?> list) {
            return cleanList(list, depth, counter);
        }
        if (value instanceof Collection<?> collection) {
            return cleanCollection(collection, depth, counter);
        }
        if (value.getClass().isArray() && !value.getClass().getComponentType().isPrimitive()) {
            return cleanArray(value, depth, counter);
        }
        if (!value.getClass().getName().startsWith(OWN_PACKAGE_PREFIX)) {
            return value;
        }
        return cleanBean(value, depth, counter);
    }

    private static Object cleanMap(Map<?, ?> map, int depth, int[] counter) {
        for (Map.Entry entry : map.entrySet()) {
            Object original = entry.getValue();
            Object cleaned = cleanValue(original, depth + 1, counter);
            if (cleaned != original) {
                setMapEntry(entry, cleaned);
            }
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private static void setMapEntry(Map.Entry entry, Object value) {
        try {
            entry.setValue(value);
        } catch (UnsupportedOperationException ignored) {
            // 不可变 Map 直接跳过
        }
    }

    private static Object cleanList(List<?> list, int depth, int[] counter) {
        ListIterator iterator = list.listIterator();
        while (iterator.hasNext()) {
            Object original = iterator.next();
            Object cleaned = cleanValue(original, depth + 1, counter);
            if (cleaned != original) {
                try {
                    iterator.set(cleaned);
                } catch (UnsupportedOperationException ignored) {
                    return list;
                }
            }
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static Object cleanCollection(Collection<?> collection, int depth, int[] counter) {
        List<Object> items = new ArrayList<>(collection);
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            Object cleaned = cleanValue(items.get(i), depth + 1, counter);
            if (cleaned != items.get(i)) {
                items.set(i, cleaned);
                changed = true;
            }
        }
        if (changed) {
            try {
                ((Collection<Object>) collection).clear();
                ((Collection<Object>) collection).addAll(items);
            } catch (UnsupportedOperationException ignored) {
                // 不可变集合直接跳过
            }
        }
        return collection;
    }

    private static Object cleanArray(Object array, int depth, int[] counter) {
        int length = Array.getLength(array);
        for (int i = 0; i < length; i++) {
            Object original = Array.get(array, i);
            Object cleaned = cleanValue(original, depth + 1, counter);
            if (cleaned != original) {
                Array.set(array, i, cleaned);
            }
        }
        return array;
    }

    private static Object cleanBean(Object bean, int depth, int[] counter) {
        for (Field field : fieldsOf(bean.getClass())) {
            try {
                Object original = field.get(bean);
                // 所有字符串统一走"摘除可执行片段"策略：保留安全排版标签，
                // 但绝不把 onerror / javascript: / <script 等字面串留在库里
                Object cleaned = cleanValue(original, depth + 1, counter);
                if (cleaned != original) {
                    field.set(bean, cleaned);
                }
            } catch (Exception ignored) {
                // 单个字段失败不影响其余字段
            }
        }
        return bean;
    }



    /**
     * 取可用于写入的实例字段（结果缓存）。
     */
    private static Field[] fieldsOf(Class<?> clazz) {
        return FIELD_CACHE.computeIfAbsent(clazz, key -> {
            List<Field> fields = new ArrayList<>();
            for (Class<?> current = key; current != null && current != Object.class;
                 current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    int modifiers = field.getModifiers();
                    if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)
                            || field.isSynthetic()) {
                        continue;
                    }
                    if (field.getType().isPrimitive() || field.getType() == Class.class) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                        fields.add(field);
                    } catch (Exception ignored) {
                        // 无法访问的字段跳过
                    }
                }
            }
            return fields.toArray(new Field[0]);
        });
    }

    /**
     * 是否需要遍历该类型（供外部快速判断，避免无意义的调用）。
     *
     * @param value 待判断对象
     * @return true 表示可能是含字符串的对象图
     */
    public static boolean supported(Object value) {
        return value != null && (value instanceof Map || value instanceof Collection
                || value.getClass().isArray()
                || value.getClass().getName().startsWith(OWN_PACKAGE_PREFIX));
    }
}
