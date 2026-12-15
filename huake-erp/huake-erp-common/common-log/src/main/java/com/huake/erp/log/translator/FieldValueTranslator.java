package com.huake.erp.log.translator;

import com.huake.erp.model.base.annotation.FieldType;

/**
 * 字段值翻译器接口
 * 用于将字段的原始值翻译为用户可读的显示文本
 * 支持国际化和枚举值翻译
 *
 * @author xiaokang
 * @since 2026-01-13
 */
public interface FieldValueTranslator {

    /**
     * 翻译字段值
     *
     * @param value     原始值
     * @param fieldType 字段类型
     * @param enumType  枚举类型（当fieldType为ENUM时使用）
     * @return 翻译后的显示文本
     */
    String translate(Object value, FieldType fieldType, String enumType);

    /**
     * 翻译字段标签（字段名称）
     *
     * @param fieldLabel     字段默认标签
     * @param fieldLabelI18n 字段国际化key
     * @return 翻译后的字段名称
     */
    String translateFieldLabel(String fieldLabel, String fieldLabelI18n, Object[] titleParams);
}
