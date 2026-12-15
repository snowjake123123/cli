package com.huake.erp.i18n.util;

import com.huake.erp.i18n.constant.I18nDateConstant;
import com.huake.erp.i18n.constant.I18nFieldTypeConstant;
import com.huake.erp.model.base.i18n.I18nField;
import com.huake.erp.model.base.i18n.I18nFieldProperty;
import com.huake.erp.model.base.i18n.I18nParam;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 构建I18nParam 数据
 *
 * @author heyangyang
 * @since 2025-09-30
 */

public final class I18nParamBuilder {
    private String key;
    private List<I18nField> fieldList = new ArrayList<>();

    /**
     * 私有构造函数，强制使用create()方法创建实例
     */
    private I18nParamBuilder() {
    }

    /**
     * 创建实例
     *
     * @return I18nParamBuilder实例
     */
    public static I18nParamBuilder create() {
        return new I18nParamBuilder();
    }

    /**
     * 设置国际化键值
     *
     * @param key 国际化键，如：CRM_SUPERIOR_GUIDANCE
     * @return 当前实例
     */
    public I18nParamBuilder key(String key) {
        this.key = key;
        return this;
    }

    /**
     * 添加通用字段
     *
     * @param fieldName 字段名称
     * @param type      字段类型
     * @param value     字段值
     * @return 当前实例
     */
    public I18nParamBuilder addField(String fieldName, String type, Object value) {
        return addField(fieldName, type, value, null);
    }

    /**
     * 添加带格式键的通用字段
     *
     * @param fieldName 字段名称
     * @param type      字段类型
     * @param value     字段值
     * @param formatKey 格式键，用于日期等需要格式化的字段
     * @return 当前实例
     */
    public I18nParamBuilder addField(String fieldName, String type, Object value, String formatKey) {
        I18nField field = new I18nField();
        field.setFiled(fieldName);

        I18nFieldProperty property = new I18nFieldProperty();
        property.setType(type);
        property.setValue(value != null ? String.valueOf(value) : null);

        if (formatKey != null) {
            property.setFormatKey(formatKey);
        }

        field.setProperty(property);
        fieldList.add(field);
        return this;
    }

    /**
     * 添加字符串类型字段
     *
     * @param fieldName 字段名称
     * @param value     字符串值
     * @return 当前实例
     */
    public I18nParamBuilder addStringField(String fieldName, String value) {
        return addField(fieldName, I18nFieldTypeConstant.STRING, value);
    }

    /**
     * 添加整数类型字段
     *
     * @param fieldName 字段名称
     * @param value     整数值
     * @return 当前实例
     */
    public I18nParamBuilder addIntegerField(String fieldName, Integer value) {
        return addField(fieldName, I18nFieldTypeConstant.INTEGER, value);
    }

    /**
     * 添加日期类型字段（使用默认格式）
     *
     * @param fieldName 字段名称
     * @param date      日期值
     * @return 当前实例
     */
    public I18nParamBuilder addDateField(String fieldName, Date date) {
        return addDateField(fieldName, date, I18nDateConstant.DATE_FORMAT_SHORT_MMDD_FULL);
    }

    /**
     * 添加日期类型字段（自定义格式）
     *
     * @param fieldName 字段名称
     * @param date      日期值
     * @param formatKey 日期格式键
     * @return 当前实例
     */
    public I18nParamBuilder addDateField(String fieldName, Date date, String formatKey) {
        Instant instant = date.toInstant();
        ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault());
        DateTimeFormatter isoFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
        String formattedDate = zonedDateTime.format(isoFormatter);
        return addField(fieldName, I18nFieldTypeConstant.DATE, formattedDate, formatKey);
    }

    /**
     * 添加字符串类型字段
     *
     * @param fieldName 字段名称
     * @param value     字符串值
     * @return 当前实例
     */
    public I18nParamBuilder addI18nKeyField(String fieldName, String value) {
        return addField(fieldName, I18nFieldTypeConstant.I18N_KEY, value);
    }

    /**
     * 构建I18nParam对象
     *
     * @return 配置完成的I18nParam实例
     * @throws IllegalArgumentException 如果key为空或fieldList为空
     */
    public I18nParam build() {
        I18nParam i18nParam = new I18nParam();
        i18nParam.setKey(key);
        i18nParam.setFieldList(fieldList);
        return i18nParam;
    }


}
