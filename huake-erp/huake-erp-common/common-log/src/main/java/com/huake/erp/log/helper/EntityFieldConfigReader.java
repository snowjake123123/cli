package com.huake.erp.log.helper;

import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * 实体类字段配置读取器
 * 用于从实体类上读取@FieldConfig注解配置
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
public class EntityFieldConfigReader {

    /**
     * 字段配置信息（内部使用）
     */
    public static class EntityFieldConfig {
        private Field field;
        private String fieldName;
        private FieldConfig annotation;

        public EntityFieldConfig(Field field, FieldConfig annotation) {
            this.field = field;
            this.fieldName = field.getName();
            this.annotation = annotation;
        }

        public Field getField() {
            return field;
        }

        public String getFieldName() {
            return fieldName;
        }

        public FieldConfig getAnnotation() {
            return annotation;
        }
    }

    /**
     * 从实体类中读取所有带@FieldConfig注解的字段
     *
     * @param entityClass 实体类
     * @return 字段配置列表
     */
    public static List<EntityFieldConfig> readFieldConfigs(Class<?> entityClass) {
        List<EntityFieldConfig> configs = new ArrayList<>();

        if (entityClass == null) {
            return configs;
        }

        try {
            // 获取所有字段（包括父类）
            Field[] fields = ReflectUtil.getFields(entityClass);

            for (Field field : fields) {
                // 检查字段是否有@FieldConfig注解
                FieldConfig annotation = field.getAnnotation(FieldConfig.class);
                if (annotation != null && !annotation.ignore()) {
                    // 设置字段可访问
                    field.setAccessible(true);
                    configs.add(new EntityFieldConfig(field, annotation));
                }
            }
        } catch (Exception e) {
            log.error("读取实体类字段配置失败: entityClass={}", entityClass.getName(), e);
        }

        return configs;
    }

    /**
     * 从实体类上读取@FieldChangeLog注解
     *
     * @param entityClass 实体类
     * @return FieldChangeLog注解，如果没有则返回null
     */
    public static FieldChangeLog readFieldChangeLogAnnotation(Class<?> entityClass) {
        if (entityClass == null) {
            return null;
        }

        return entityClass.getAnnotation(FieldChangeLog.class);
    }

    /**
     * 获取实体名称
     * 如果注解中指定了entityName则使用指定的，否则使用类名
     *
     * @param entityClass 实体类
     * @return 实体名称
     */
    public static String getEntityName(Class<?> entityClass) {
        if (entityClass == null) {
            return null;
        }

        FieldChangeLog annotation = readFieldChangeLogAnnotation(entityClass);
        if (annotation != null && StringUtils.isNotBlank(annotation.entityName())) {
            return annotation.entityName();
        }

        // 使用类的简单名称
        return entityClass.getSimpleName();
    }
}
