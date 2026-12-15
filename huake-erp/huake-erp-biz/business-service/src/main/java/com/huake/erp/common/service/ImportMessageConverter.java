package com.huake.erp.common.service;

import cn.hutool.core.map.MapUtil;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.response.IResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class ImportMessageConverter {
    private static final Map<String, Map<String, String>> I18N_MAP = new ConcurrentHashMap<>();
    @Resource
    private I18nConverter i18nConverter;

    public Map<String, String> getMessage() {
        // 1. 空值校验：避免i18nConverter未注入导致空指针
        if (i18nConverter == null) {
            return Maps.newConcurrentMap();
        }

        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> resultMap = I18N_MAP.getOrDefault(locale.getLanguage(), Maps.newConcurrentMap());
        // 2. 若已加载过，直接返回（避免重复反射）
        if (MapUtil.isNotEmpty(resultMap)) {
            return resultMap;
        }
        // 获取类中所有的 ErrorCodeModel 字段
        Field[] fields = ImportConstants.class.getDeclaredFields();
        for (Field field : fields) {
            // 只处理String类型的静态常量
            if (field.getType() == String.class && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                try {
                    field.setAccessible(true); // 允许访问私有静态字段

                    // 修复原代码错误：field.get(null) 读取静态字段（静态字段无实例，传null）
                    String key = (String) field.get(null);

                    // 4. 获取国际化文案（默认使用中文Locale，也可自定义传入）
                    String value = i18nConverter.convertConstant(key, locale);

                    // 5. 非空校验后存入Map
                    if (key != null && value != null) {
                        resultMap.put(key, value);
                    }
                } catch (IllegalAccessException e) {
                    // 优化异常处理：打印具体字段名，便于排查
                    log.error("加载ImportConstants字段[{}]失败：{}", field.getName(), e.getMessage(), e);
                }
            }
        }
        I18N_MAP.put(locale.getLanguage(), resultMap);
        return resultMap;
    }

    /**
     * 重载方法：指定语言获取国际化文案
     *
     * @param locale 语言（如Locale.ENGLISH）
     * @return 对应语言的常量key -> 文案映射
     */
    public Map<String, String> getMessage(Locale locale) {
        // 1. 空值校验：避免i18nConverter未注入导致空指针
        if (i18nConverter == null) {
            return Maps.newConcurrentMap();
        }
        // 1. 空值校验：避免i18nConverter未注入导致空指针
        if (locale == null) {
            return Maps.newConcurrentMap();
        }
        // 清空原有缓存（避免多语言混存）
        I18N_MAP.remove(locale.getLanguage());

        Map<String, String> resultMap = I18N_MAP.getOrDefault(locale.getLanguage(), Maps.newConcurrentMap());

        Field[] fields = ImportConstants.class.getDeclaredFields();
        for (Field field : fields) {
            if (field.getType() == String.class && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                try {
                    field.setAccessible(true);
                    String key = (String) field.get(null);
                    String value = i18nConverter.convertConstant(key, locale);
                    if (key != null && value != null) {
                        resultMap.put(key, value);
                    }
                } catch (IllegalAccessException e) {
                    log.error("加载ImportConstants字段[{}]失败：{}", field.getName(), e.getMessage(), e);
                }
            }
        }
        I18N_MAP.put(locale.getLanguage(), resultMap);
        return resultMap;
    }

    public String convertMessage(IResultCode resultCode, Locale locale) {
        return i18nConverter.convertConstant(resultCode.getCode(), locale);
    }
}
