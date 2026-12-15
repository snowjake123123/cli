package com.huake.erp.model.base.agent.desens;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 写请求脱敏占位回填扫描器。
 *
 * <p>在 Agent 写操作统一入口对请求对象做有界反射扫描：</p>
 * <ul>
 *     <li>标注 {@link AgentMask} 且类型可识别占位的字符串字段，按类型匹配掩码；</li>
 *     <li>{@code fields} 等动态字段 Map 的字符串值，按强结构化掩码匹配，覆盖自定义联系方式字段；</li>
 *     <li>嵌套 POJO、集合、数组递归，深度与访问对象数有界。</li>
 * </ul>
 *
 * <p>自由文本、城市级截断地址不参与占位拒绝，避免误杀 Markdown、乘号、规格与正常地址片段。
 * 命中后只返回字段路径用于日志，不回显提交值，避免敏感内容进入日志。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentWriteMaskScanner {

    /**
     * 最大递归深度。
     */
    private static final int MAX_DEPTH = 4;

    /**
     * 单次扫描最多访问的节点数，防止异常大集合拖垮写请求。
     */
    private static final int MAX_VISITED = 500;

    private AgentWriteMaskScanner() {
    }

    /**
     * 查找请求对象中第一个脱敏占位字段。
     *
     * @param root 请求 VO，允许为 null
     * @return 命中字段路径（如 {@code phone}、{@code fields.email}、{@code contacts[1].phone}）；未命中返回 null
     */
    public static String findMaskedField(Object root) {
        if (root == null) {
            return null;
        }
        return walk(root, "", 0, new AtomicInteger());
    }

    /**
     * 递归遍历单个值。
     *
     * @param value   当前值
     * @param path    当前字段路径
     * @param depth   当前深度
     * @param visited 已访问节点计数
     * @return 命中路径或 null
     */
    private static String walk(Object value, String path, int depth, AtomicInteger visited) {
        if (value == null || depth > MAX_DEPTH || visited.get() >= MAX_VISITED) {
            return null;
        }
        visited.incrementAndGet();
        if (value instanceof String) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            return walkMap(map, path, depth, visited);
        }
        if (value instanceof Collection<?> collection) {
            return walkCollection(collection, path, depth, visited);
        }
        if (value.getClass().isArray()) {
            return walkArray(value, path, depth, visited);
        }
        if (isSimpleValueType(value.getClass())) {
            return null;
        }
        return walkPojo(value, path, depth, visited);
    }

    /**
     * 扫描 POJO 字段（含父类）。
     *
     * @param pojo    目标对象
     * @param path    当前路径
     * @param depth   深度
     * @param visited 访问计数
     * @return 命中路径或 null
     */
    private static String walkPojo(Object pojo, String path, int depth, AtomicInteger visited) {
        Class<?> clazz = pojo.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()
                        || field.getName().contains("$")) {
                    continue;
                }
                Class<?> fieldType = field.getType();
                if (isSimpleValueType(fieldType)) {
                    Object fieldValue = readField(pojo, field);
                    if (fieldValue instanceof String text) {
                        AgentMask annotation = field.getAnnotation(AgentMask.class);
                        if (annotation != null
                                && AgentMaskPlaceholder.isMasked(text, annotation.value())) {
                            return appendPath(path, field.getName());
                        }
                    }
                    continue;
                }
                Object fieldValue = readField(pojo, field);
                if (fieldValue == null) {
                    continue;
                }
                String fieldPath = appendPath(path, field.getName());
                String hit = walk(fieldValue, fieldPath, depth + 1, visited);
                if (hit != null) {
                    return hit;
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    /**
     * 扫描 Map：字符串值按强掩码识别，其余值递归。
     *
     * @param map     Map
     * @param path    路径
     * @param depth   深度
     * @param visited 访问计数
     * @return 命中路径或 null
     */
    private static String walkMap(Map<?, ?> map, String path, int depth, AtomicInteger visited) {
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (visited.get() >= MAX_VISITED) {
                return null;
            }
            Object key = entry.getKey();
            String entryPath = appendPath(path, key == null ? "null" : key.toString());
            Object value = entry.getValue();
            if (value instanceof String text) {
                if (AgentMaskPlaceholder.isStrongMaskedValue(text)) {
                    return entryPath;
                }
                continue;
            }
            String hit = walk(value, entryPath, depth + 1, visited);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    /**
     * 扫描集合。
     *
     * @param collection 集合
     * @param path       路径
     * @param depth      深度
     * @param visited    访问计数
     * @return 命中路径或 null
     */
    private static String walkCollection(Collection<?> collection, String path, int depth,
                                         AtomicInteger visited) {
        int index = 0;
        for (Object element : collection) {
            if (visited.get() >= MAX_VISITED) {
                return null;
            }
            String elementPath = path + "[" + index + "]";
            if (element instanceof String text) {
                if (AgentMaskPlaceholder.isStrongMaskedValue(text)) {
                    return elementPath;
                }
            } else {
                String hit = walk(element, elementPath, depth + 1, visited);
                if (hit != null) {
                    return hit;
                }
            }
            index++;
        }
        return null;
    }

    /**
     * 扫描数组。
     *
     * @param array   数组
     * @param path    路径
     * @param depth   深度
     * @param visited 访问计数
     * @return 命中路径或 null
     */
    private static String walkArray(Object array, String path, int depth, AtomicInteger visited) {
        int length = Array.getLength(array);
        for (int i = 0; i < length; i++) {
            if (visited.get() >= MAX_VISITED) {
                return null;
            }
            String elementPath = path + "[" + i + "]";
            Object element = Array.get(array, i);
            if (element instanceof String text) {
                if (AgentMaskPlaceholder.isStrongMaskedValue(text)) {
                    return elementPath;
                }
            } else {
                String hit = walk(element, elementPath, depth + 1, visited);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    /**
     * 拼接字段路径。
     *
     * @param parent 父路径
     * @param name   当前字段名
     * @return 拼接后的路径
     */
    private static String appendPath(String parent, String name) {
        return parent.isEmpty() ? name : parent + "." + name;
    }

    /**
     * 反射读取字段值，失败时跳过该字段。
     *
     * @param target 目标对象
     * @param field  字段
     * @return 字段值或 null
     */
    private static Object readField(Object target, Field field) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /**
     * 是否为无需递归的简单值类型。
     *
     * @param clazz 类型
     * @return true 表示跳过其内部结构
     */
    private static boolean isSimpleValueType(Class<?> clazz) {
        if (clazz.isPrimitive() || Number.class.isAssignableFrom(clazz)
                || Boolean.class == clazz || Character.class == clazz
                || Enum.class.isAssignableFrom(clazz)) {
            return true;
        }
        String name = clazz.getName();
        return name.startsWith("java.lang.") || name.startsWith("java.time.")
                || name.startsWith("java.util.Date") || name.startsWith("java.math.")
                || name.startsWith("java.util.UUID");
    }
}
