package com.huake.erp.i18n.convert;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.i18n.constant.I18nFieldTypeConstant;
import com.huake.erp.model.base.i18n.I18nField;
import com.huake.erp.model.base.i18n.I18nFieldProperty;
import com.huake.erp.model.base.i18n.I18nParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 数据转换信息
 *
 * @author heyangyang
 * @since 2025-09-25
 */
@Slf4j
@Component
public class I18nConverter {

    private final NamedParamMessageSource namedParamMessageSource;
    private final MessageSource messageSource;

    public I18nConverter(NamedParamMessageSource namedParamMessageSource, MessageSource messageSource) {
        this.namedParamMessageSource = namedParamMessageSource;
        this.messageSource = messageSource;
    }

    public String convertConstant(Integer code, Locale locale) {
        if (Objects.isNull(code)) {
            return null;
        }
        String lang = "zh";
        if (Objects.nonNull(locale)) {
            lang = locale.getLanguage();
        }
        try {
            return messageSource.getMessage(code.toString(), null, Locale.forLanguageTag(lang));
        } catch (NoSuchMessageException e) {
            log.error("i18n message not found, code: {}", code, e);
            return "";
        }
    }

    public String convertConstant(String constantKey, Locale locale) {
        if (StringUtils.isBlank(constantKey)) {
            return null;
        }
        String lang = "zh";
        if (Objects.nonNull(locale)) {
            lang = locale.getLanguage();
        }
        try {
            return messageSource.getMessage(constantKey, null, Locale.forLanguageTag(lang));
        } catch (NoSuchMessageException e) {
            log.error("i18n message not found, constantKey: {}", constantKey, e);
            return "";
        }
    }

    /**
     * 数据转换
     *
     * @param list               数据
     * @param paramFunction      参数转换方法
     * @param chargeUserNameFunc 设置值方法
     * @param lang               语言信息
     * @param <T>                泛型
     */
    public <T> void convertData(List<T> list, Function<T, I18nParam> paramFunction, BiConsumer<T, String> chargeUserNameFunc, String lang) {

        if (CollUtil.isEmpty(list)) {
            return;
        }

        for (T t : list) {
            I18nParam i18nParam = paramFunction.apply(t);
            if (Objects.isNull(i18nParam)) {
                continue;
            }

            // 设置值
            String langMsg = convert(i18nParam, lang);
            if (StringUtils.isNotBlank(langMsg)) {
                chargeUserNameFunc.accept(t, langMsg);
            }
        }
    }

    /**
     * 通用转换方法：将“模板+参数”转换为指定语言的文本
     *
     * @param i18nParams 模板以及参数信息
     * @param lang       目标语言
     */
    public String convert(I18nParam i18nParams, String lang) {
        if (Objects.isNull(i18nParams)) {
            return null;
        }

        // 2. 转换参数（处理日期、状态等类型）
        List<I18nField> i18nFieldList = i18nParams.getFieldList();
//        Map<String, Object> processedParams = processParams(rawParams, lang);
        Map<String, Object> processedParams = processParams(i18nFieldList, lang);

        // 3. 解析模板生成文本
        return namedParamMessageSource.getMessage(
                i18nParams.getKey(),
                processedParams,
                Locale.forLanguageTag(lang)
        );
    }

    /**
     * 通用转换方法：将“模板+参数”转换为指定语言的文本
     */
    private final Pattern pattern = Pattern.compile("\\{([^}]*)\\}");

    /**
     * 通用转换方法：将“模板+参数”转换为指定语言的文本
     *
     * @param msg  模板
     * @param lang 语言
     */
    public String convertStr(String msg, String lang) {
        Matcher matcher = pattern.matcher(msg);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            // 提取 { } 中的 key
            String messageKey = matcher.group(1);
            String replacement = messageSource.getMessage(messageKey, null, Locale.forLanguageTag(lang));
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
        }
        // 添加剩余部分
        matcher.appendTail(buffer);
        // 最终替换完成的字符串
        return buffer.toString();
    }

    /**
     * 处理参数：根据类型转换（核心：多日期差异化格式化）
     */
    private Map<String, Object> processParams(List<I18nField> i18nFieldList, String lang) {
        Map<String, Object> result = new HashMap<>();
        Locale locale = Locale.forLanguageTag(lang);


        for (I18nField i18nField : i18nFieldList) {
            String paramKey = i18nField.getFiled(); // 如“expireDate”“notifyDate”
            I18nFieldProperty property = i18nField.getProperty();
            // 根据参数类型处理
            switch (property.getType()) {
                case I18nFieldTypeConstant.DATE:
                    // 日期类型：根据formatKey格式化（支持多日期差异化）
                    String dateStr = property.getValue();
                    ZonedDateTime zonedDateTime = ZonedDateTime.parse(dateStr);
                    // --- 步骤 2: 转换为 java.util.Date (如果你的业务流程必须要有这个对象) ---
                    Date dateFromIso = Date.from(zonedDateTime.toInstant());
                    // --- 步骤 3: 准备输出格式 ---
                    String formatKey = property.getFormatKey();
                    String datePattern = messageSource.getMessage(formatKey, new Object[0], "yyyy-MM-dd", locale);
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern(datePattern, locale);
                    // --- 步骤 4: 格式化日期 ---
                    ZonedDateTime zdtForFormatting = dateFromIso.toInstant().atZone(ZoneId.systemDefault());
                    result.put(paramKey, zdtForFormatting.format(formatter));
                    break;
                case "STATUS":
                    // 状态类型：根据i18nKey国际化
//                    String i18nKey = (String) paramMeta.get("i18nKey");
//                    result.put(paramKey, messageSource.getMessage(i18nKey, new Object[0], i18nKey, locale));
//                    break;
                case "NUMBER":
                case I18nFieldTypeConstant.STRING:
                    // 数字/文本直接使用
                    result.put(paramKey, convertStr(property.getValue(), lang));
                    break;
                case I18nFieldTypeConstant.I18N_KEY:
                    result.put(paramKey, messageSource.getMessage(property.getValue(), null, Locale.forLanguageTag(lang)));
                    break;
                default:
                    result.put(paramKey, property.getValue()); // 默认直接使用
            }
        }
        return result;
    }


    public Map<String, String> getEnumI18nMap(Locale locale,
                                              Class<?> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants())
                .collect(Collectors.toMap(
                        enumConstant -> {
                            try {
                                Method method = enumClass.getMethod("getI18nKey");
                                return (String) method.invoke(enumConstant);
                            } catch (Exception e) {
                                throw new RuntimeException("枚举类缺少getI18nKey()方法: " + enumClass.getName(), e);
                            }
                        },
                        enumConstant -> {
                            try {
                                Method method = enumClass.getMethod("getI18nKey");
                                String i18nKey = (String) method.invoke(enumConstant);
                                return messageSource.getMessage(i18nKey, null, locale);
                            } catch (Exception e) {
                                throw new RuntimeException("枚举类缺少getI18nKey()方法: " + enumClass.getName(), e);
                            }
                        }
                ));
    }
}
