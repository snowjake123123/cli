package com.huake.erp.common.config.i18n;

import org.springframework.context.support.ReloadableResourceBundleMessageSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 让拆分后的中文资源直接回退到默认文件。
 *
 * @author sunxk
 * @since 2026-10-28
 */
public class I18nMessageSource extends ReloadableResourceBundleMessageSource {

    /**
     * 其他资源族保持原有的系统语言回退行为。
     */
    @Override
    protected List<String> calculateAllFilenames(String basename, Locale locale) {
        if ("zh".equals(locale.getLanguage()) && (basename.equals("classpath:i18n/messages")
                || basename.equals("classpath:i18n/validation") || basename.startsWith("classpath:i18n/error-code/"))) {
            List<String> filenames = new ArrayList<>(calculateFilenamesForLocale(basename, locale));
            filenames.add(basename);
            return filenames;
        }
        return super.calculateAllFilenames(basename, locale);
    }
}
