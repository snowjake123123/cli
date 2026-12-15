package com.huake.erp.log.translator;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.model.base.annotation.FieldType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/**
 * 字段值翻译器实现类
 * 负责将字段的原始值翻译为用户可读的显示文本
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Component
public class FieldValueTranslatorImpl implements FieldValueTranslator {

    private final MessageSource messageSource;

    public FieldValueTranslatorImpl(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @Override
    public String translate(Object value, FieldType fieldType, String enumType) {
        if (Objects.isNull(value)) {
            return null;
        }

        Locale localeObj = UserLocaleContextHolder.getLocale();

        try {
            switch (fieldType) {
                case STRING:
                    return translateString(value);

                case NUMBER:
                    return translateNumber(value);

                case BIG_DECIMAL:
                    return translateBigDecimal(value);

                case DATE:
                    return translateDate(value, localeObj, false);

                case DATETIME:
                    return translateDate(value, localeObj, true);

                case BOOLEAN:
                    return translateBoolean(value, localeObj);

                case ENUM:
                    return translateEnum(value, enumType, localeObj);

                case DICT:
                    return translateDict(value, enumType, localeObj);

                case REFERENCE:
                    // 引用类型需要额外处理，这里暂时返回原始值
                    return value.toString();

                default:
                    return value.toString();
            }
        } catch (Exception e) {
            log.warn("翻译字段值失败: value={}, fieldType={}, enumType={}", value, fieldType, enumType, e);
            return value.toString();
        }
    }

    @Override
    public String translateFieldLabel(String fieldLabel, String fieldLabelI18n, Object[] titleParams) {
        // 如果没有配置国际化key，直接返回字段标签
        if (StringUtils.isBlank(fieldLabelI18n)) {
            return StringUtils.isNotBlank(fieldLabel) ? fieldLabel : "";
        }

        try {
            // 尝试从国际化配置中获取翻译
            String translated = messageSource.getMessage(fieldLabelI18n, titleParams, UserLocaleContextHolder.getLocale());
            return StringUtils.isNotBlank(translated) ? translated : fieldLabel;
        } catch (Exception e) {
            // 如果翻译失败，返回默认字段标签
            log.debug("翻译字段标签失败: fieldLabelI18n={}, 使用默认值: {}", fieldLabelI18n, fieldLabel);
            return StringUtils.isNotBlank(fieldLabel) ? fieldLabel : fieldLabelI18n;
        }
    }

    /**
     * 翻译字符串类型
     */
    private String translateString(Object value) {
        return value.toString();
    }

    /**
     * 翻译数字类型
     */
    private String translateNumber(Object value) {
        return value.toString();
    }

    /**
     * 翻译数字类型
     */
    private String translateBigDecimal(Object value) {
        if (value == null) {
            return null;
        }

        BigDecimal bd;
        if (value instanceof BigDecimal) {
            bd = (BigDecimal) value;
        } else {
            bd = new BigDecimal(value.toString());
        }

        return bd.stripTrailingZeros().toPlainString();
    }


    /**
     * 翻译日期类型
     */
    private String translateDate(Object value, Locale locale, boolean includeTime) {
        try {
            Date date;
            if (value instanceof Date) {
                date = (Date) value;
            } else if (value instanceof Long) {
                date = new Date((Long) value);
            } else if (value instanceof String) {
                // 尝试解析字符串为日期
                date = DateUtil.parse((String) value);
            } else {
                return value.toString();
            }

            // 根据语言环境选择日期格式
            String pattern = getDatePattern(locale, includeTime);
            SimpleDateFormat sdf = new SimpleDateFormat(pattern, locale);
            return sdf.format(date);
        } catch (Exception e) {
            log.warn("翻译日期失败: value={}", value, e);
            return value.toString();
        }
    }

    /**
     * 获取日期格式模式
     */
    private String getDatePattern(Locale locale, boolean includeTime) {
        String language = locale.getLanguage();

        if (includeTime) {
            // 日期时间格式
            if ("zh".equals(language)) {
                return "yyyy-MM-dd HH:mm:ss";
            } else {
                return "yyyy-MM-dd HH:mm:ss"; // 可以根据需要调整英文格式
            }
        } else {
            // 仅日期格式
            if ("zh".equals(language)) {
                return "yyyy-MM-dd";
            } else {
                return "yyyy-MM-dd"; // 可以根据需要调整英文格式
            }
        }
    }

    /**
     * 翻译布尔类型
     */
    private String translateBoolean(Object value, Locale locale) {
        boolean boolValue;
        if (value instanceof Boolean) {
            boolValue = (Boolean) value;
        } else if (value instanceof String) {
            boolValue = Boolean.parseBoolean((String) value);
        } else if (value instanceof Number) {
            boolValue = ((Number) value).intValue() != 0;
        } else {
            return value.toString();
        }

        // 尝试从国际化配置中获取翻译
        String i18nKey = boolValue ? "common.yes" : "common.no";
        try {
            return messageSource.getMessage(i18nKey, null, locale);
        } catch (Exception e) {
            // 如果翻译失败，返回默认值
            return boolValue ? ("zh".equals(locale.getLanguage()) ? "是" : "Yes")
                    : ("zh".equals(locale.getLanguage()) ? "否" : "No");
        }
    }

    /**
     * 翻译枚举类型
     * 枚举值的国际化key格式：enum.{EnumType}.{value}
     * 例如：enum.UserStatus.0 -> "启用"
     * enum.UserStatus.1 -> "禁用"
     */
    private String translateEnum(Object value, String enumType, Locale locale) {
        if (StringUtils.isBlank(enumType)) {
            log.warn("枚举类型为空，无法翻译: value={}", value);
            return value.toString();
        }

        // 构建国际化key: enum.{EnumType}.{value}
        String i18nKey = String.format("enum.%s.%s", enumType, value);

        try {
            return messageSource.getMessage(i18nKey, null, locale);
        } catch (Exception e) {
            // 如果翻译失败，返回原始值
            log.debug("翻译枚举值失败: i18nKey={}, 使用原始值: {}", i18nKey, value);
            return value.toString();
        }
    }

    /**
     * 翻译字典类型
     * 字典值的国际化key格式：dict.{DictType}.{value}
     */
    private String translateDict(Object value, String dictType, Locale locale) {
        if (StringUtils.isBlank(dictType)) {
            log.warn("字典类型为空，无法翻译: value={}", value);
            return value.toString();
        }

        // 构建国际化key: dict.{DictType}.{value}
        String i18nKey = String.format("dict.%s.%s", dictType, value);

        try {
            return messageSource.getMessage(i18nKey, null, locale);
        } catch (Exception e) {
            // 如果翻译失败，返回原始值
            log.debug("翻译字典值失败: i18nKey={}, 使用原始值: {}", i18nKey, value);
            return value.toString();
        }
    }

}
