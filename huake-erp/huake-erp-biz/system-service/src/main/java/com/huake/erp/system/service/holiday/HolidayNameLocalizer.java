package com.huake.erp.system.service.holiday;

import cn.hutool.core.text.CharSequenceUtil;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 节日名称本地化
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Component
public class HolidayNameLocalizer {

    private static final String CHINA_COUNTRY_ALPHA2 = "CN";
    private static final String HOLIDAY_I18N_KEY_PREFIX = "calendar.holiday.nager.";
    private static final Locale HOLIDAY_NAME_ZH_LOCALE = Locale.CHINA;

    private final MessageSource messageSource;

    public HolidayNameLocalizer(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String getHolidayNameZh(String countryAlpha2, String holidayNameEn, String localName) {
        if (CharSequenceUtil.isBlank(holidayNameEn)) {
            return CharSequenceUtil.blankToDefault(localName, holidayNameEn);
        }
        String normalizedHolidayNameEn = normalizeHolidayNameEn(holidayNameEn);
        if (CharSequenceUtil.isBlank(normalizedHolidayNameEn)) {
            return CharSequenceUtil.blankToDefault(localName, holidayNameEn);
        }
        String defaultHolidayName = CHINA_COUNTRY_ALPHA2.equals(countryAlpha2)
                ? CharSequenceUtil.blankToDefault(localName, normalizedHolidayNameEn) : normalizedHolidayNameEn;
        String holidayNameZh = messageSource.getMessage(
                buildHolidayI18nKey(normalizedHolidayNameEn), null, defaultHolidayName, HOLIDAY_NAME_ZH_LOCALE);
        return CharSequenceUtil.blankToDefault(holidayNameZh, defaultHolidayName);
    }

    private String normalizeHolidayNameEn(String holidayNameEn) {
        if (CharSequenceUtil.isBlank(holidayNameEn)) {
            return holidayNameEn;
        }
        String result = CharSequenceUtil.trim(holidayNameEn);
        result = removePrefix(result, "Adjusted Holiday for ");
        result = removePrefix(result, "Make-up Workday for ");
        return result;
    }

    private String buildHolidayI18nKey(String holidayNameEn) {
        // 和日历查询展示保持同一套节日资源 key 生成规则，'、.、/、& 等符号统一转为下划线
        String key = Normalizer.normalize(holidayNameEn.trim(), Normalizer.Form.NFC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return HOLIDAY_I18N_KEY_PREFIX + key;
    }

    private String removePrefix(String value, String prefix) {
        if (CharSequenceUtil.isBlank(value) || CharSequenceUtil.isBlank(prefix) || !value.startsWith(prefix)) {
            return value;
        }
        return value.substring(prefix.length());
    }
}
