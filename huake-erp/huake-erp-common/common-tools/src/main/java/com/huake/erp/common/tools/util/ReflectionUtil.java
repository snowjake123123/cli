package com.huake.erp.common.tools.util;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.Field;

/**
 * 获取对应的类以及方法
 *
 * @author heyangyang
 * @since 2024-11-18
 */
public class ReflectionUtil {

    /**
     * 获取表名
     *
     * @param clazz class 类
     * @return 表名
     */
    public static String getTableName(Class<?> clazz) {
        TableName tableNameAnnotation = clazz.getAnnotation(TableName.class);
        if (tableNameAnnotation != null) {
            return tableNameAnnotation.value();
        }
        return null;
    }

    /**
     * 获取主键名
     *
     * @param clazz class 类
     * @return 主键名
     */
    public static String getFieldNamesWithColumnNames(Class<?> clazz) {
        // 主键可能声明在公共父类中，需沿继承链查找。
        Field[] fields = ReflectUtil.getFields(clazz);
        for (Field field : fields) {
            TableId tableIdAnnotation = field.getAnnotation(TableId.class);
            if (tableIdAnnotation != null) {
                return convertPropertyNameToFieldName(field.getName());
            }
        }
        return StringUtils.EMPTY;
    }

    /**
     * 获取属性对应的数据库列名
     *
     * @param clazz        class 类
     * @param propertyName 属性名
     * @return 数据库列名，属性不存在或被标记为非表字段时返回空串
     */
    public static String getColumnName(Class<?> clazz, String propertyName) {
        // 组织列可能声明在公共父类中，需沿继承链查找。
        for (Field field : ReflectUtil.getFields(clazz)) {
            if (!propertyName.equals(field.getName())) {
                continue;
            }
            TableField tableFieldAnnotation = field.getAnnotation(TableField.class);
            if (tableFieldAnnotation != null && !tableFieldAnnotation.exist()) {
                return StringUtils.EMPTY;
            }
            if (tableFieldAnnotation != null && StringUtils.isNotBlank(tableFieldAnnotation.value())) {
                return tableFieldAnnotation.value();
            }
            return convertPropertyNameToFieldName(field.getName());
        }
        return StringUtils.EMPTY;
    }

    /**
     * 将类中的属性名调整为数据库字段名
     *
     * @param propertyName 属性名
     * @return 数据库字段名
     */
    private static String convertPropertyNameToFieldName(String propertyName) {
        StringBuilder fieldName = new StringBuilder();
        for (char c : propertyName.toCharArray()) {
            if (Character.isUpperCase(c)) {
                fieldName.append("_").append(Character.toLowerCase(c));
            } else {
                fieldName.append(c);
            }
        }
        return fieldName.toString();
    }

    /**
     * 判断类中是否存在指定的表字段
     *
     * @param beanClass 类
     * @param name      字段名
     * @return 是否存在
     * @throws SecurityException 安全异常
     */
    public static boolean hasTableField(Class<?> beanClass, String name) throws SecurityException {
        final Field[] fields = ReflectUtil.getFields(beanClass, field -> {
            TableField annotation = field.getAnnotation(TableField.class);
            return annotation == null || annotation.exist();
        });
        return ArrayUtil.firstMatch((field) -> name.equals(ReflectUtil.getFieldName(field)), fields) != null;
    }

}
