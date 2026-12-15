package com.huake.erp.system.service.holiday;

import cn.hutool.core.text.CharSequenceUtil;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 节日国家名称本地化
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Component
public class CountryNameLocalizer {

    private static final String COUNTRY_I18N_KEY_PREFIX = "calendar.holiday.country.";
    private static final Locale COUNTRY_NAME_ZH_LOCALE = Locale.CHINA;

    private final MessageSource messageSource;

    public CountryNameLocalizer(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String getCountryNameZh(String countryAlpha2, String countryNameEn) {
        if (CharSequenceUtil.isBlank(countryAlpha2)) {
            return countryNameEn;
        }
        String countryNameKey = COUNTRY_I18N_KEY_PREFIX + countryAlpha2.trim().toLowerCase(Locale.ROOT);
        String countryNameZh = messageSource.getMessage(countryNameKey, null, countryNameEn, COUNTRY_NAME_ZH_LOCALE);
        return CharSequenceUtil.isBlank(countryNameZh) ? countryNameEn : countryNameZh;
    }
}
