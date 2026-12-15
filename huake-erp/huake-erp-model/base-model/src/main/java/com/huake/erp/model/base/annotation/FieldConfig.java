package com.huake.erp.model.base.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段配置注解
 * 用于配置字段的元数据信息
 * 直接标注在实体类的字段上
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface FieldConfig {

    /**
     * 字段中文名称（默认显示文本）
     * 可选项，如果不填写，将尝试使用 fieldLabelI18n 进行翻译
     *
     * @return 字段中文名称
     */
    String fieldLabel() default "";

    /**
     * 字段国际化key
     * 可选项，用于多语言支持
     * <p>
     * 例如：field.user.name、field.user.status
     *
     * @return 国际化key
     */
    String fieldLabelI18n() default "";

    /**
     * 字段类型
     * 默认为 STRING
     *
     * @return 字段类型
     */
    FieldType fieldType() default FieldType.STRING;

    /**
     * 枚举类型名称（当 fieldType = ENUM 时必填）
     * 用于枚举值的翻译
     * <p>
     * 例如：UserStatus、OrderStatus、GenderType
     * 对应国际化配置中的枚举键：enum.UserStatus.0、enum.UserStatus.1
     *
     * @return 枚举类型名称
     */
    String enumType() default "";

    /**
     * 是否忽略此字段（用于临时禁用某个字段的追踪）
     * 默认为 false
     *
     * @return 是否忽略
     */
    boolean ignore() default false;
}
