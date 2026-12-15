package com.huake.erp.common.config.i18n;


import lombok.extern.slf4j.Slf4j;

import java.util.Locale;

/**
 * 用户国际化上下文Holder
 *
 * @author xiaokang
 * @since 2025-09-19
 */
@Slf4j
public class UserLocaleContextHolder {
    private static final ThreadLocal<Locale> CONTEXT = new ThreadLocal<>();

    public static void setLocale(Locale locale) {
        CONTEXT.set(locale);
    }

    public static Locale getLocale() {
        Locale locale = CONTEXT.get();
        return locale != null ? locale : Locale.forLanguageTag("zh");
//        return locale != null ? locale : Locale.getDefault();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}

