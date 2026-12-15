package com.huake.erp.common.config.i18n;

import com.huake.erp.model.base.constants.CommonConstants;
import org.springframework.web.servlet.LocaleResolver;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Locale;

/**
 * 自定义LocaleResolver
 *
 * @author xiaokang
 * @since 2025-09-19
 */
public class UserLocaleResolver implements LocaleResolver {
    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        // 优先取 header
        String lang = request.getHeader(CommonConstants.X_LANGUAGE);
        if (lang != null && !lang.isEmpty()) {
            return Locale.forLanguageTag(lang.replace("_", "-"));
        }
        // 再从 ThreadLocal 用户上下文取（登录时写入）
        Locale locale = UserLocaleContextHolder.getLocale();
        if (locale != null) {
            return locale;
        }
        return Locale.getDefault();
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        // 通常不需要
    }
}

