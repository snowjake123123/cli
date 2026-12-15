package com.huake.erp.hr.util.attendance;

import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;

/**
 * 工作签到及签到统计共用的时长展示工具。
 *
 * @author lwk
 * @since 2026-11-19
 */
public final class HrAttSignInDurationUtil {
    private HrAttSignInDurationUtil() {
    }

    /**
     * 按小时和分钟输出，省略零值单位；无有效时长时显示横线。
     *
     * @param minutes 时长分钟数，可为空
     * @param converter 国际化转换器
     * @return 当前语言的时长文案
     */
    public static String format(Long minutes, I18nConverter converter) {
        if (minutes == null || minutes <= 0) {
            return "—";
        }
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours == 0) {
            return String.format(converter.convertConstant("hr.att.sign.in.duration.minutes",
                    UserLocaleContextHolder.getLocale()), remainingMinutes);
        }
        if (remainingMinutes == 0) {
            return String.format(converter.convertConstant("hr.att.sign.in.duration.hours",
                    UserLocaleContextHolder.getLocale()), hours);
        }
        return String.format(converter.convertConstant("hr.att.sign.in.duration.hours.minutes",
                UserLocaleContextHolder.getLocale()), hours, remainingMinutes);
    }
}
