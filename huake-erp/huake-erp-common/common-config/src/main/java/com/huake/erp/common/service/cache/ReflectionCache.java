package com.huake.erp.common.service.cache;

import com.huake.erp.common.tools.util.ReflectionUtil;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 反射类处理
 *
 * @author heyangyang
 * @since 2024-11-18
 */
public class ReflectionCache {

    private static final ConcurrentHashMap<Class<?>, String> TABLE_NAME_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, String> FIELD_COLUMN_MAP_CACHE = new ConcurrentHashMap<>();

    /**
     * 获取表名
     *
     * @param clazz class 类
     * @return 表名
     */
    public static String getTableName(Class<?> clazz) {
        return TABLE_NAME_CACHE.computeIfAbsent(clazz, ReflectionUtil::getTableName);
    }

    /**
     * 获取主键名
     *
     * @param clazz class 类
     * @return 主键名
     */
    public static String getFieldNamesWithColumnNames(Class<?> clazz) {
        return FIELD_COLUMN_MAP_CACHE.computeIfAbsent(clazz, ReflectionUtil::getFieldNamesWithColumnNames);
    }

}
