package com.huake.erp.hr.util.attendance;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 考勤Wi-Fi名称与BSSID统一校验、规范化工具。
 *
 * @author lwk
 * @since 2026-11-26
 */
public final class HrAttWifiUtil {

    private static final String UNKNOWN_SSID = "<unknown ssid>";
    private static final Pattern BSSID_SEGMENT_PATTERN = Pattern.compile("^[0-9a-fA-F]{1,2}$");
    private static final Set<String> INVALID_BSSID = Set.of(
            "02:00:00:00:00:00",
            "00:00:00:00:00:00",
            "FF:FF:FF:FF:FF:FF"
    );

    private HrAttWifiUtil() {
    }

    /**
     * 将六段十六进制BSSID规范化为左补零、大写、冒号分隔格式。
     *
     * @param bssid 原始BSSID
     * @return 规范化BSSID；格式错误、空白或属于无效占位地址时返回null
     */
    public static String normalizeBssid(String bssid) {
        if (StrUtil.isBlank(bssid)) {
            return null;
        }
        String[] segments = bssid.trim().split(":", NumberConstants.MINUS_ONE);
        if (segments.length != NumberConstants.SIX) {
            return null;
        }
        StringBuilder normalized = new StringBuilder();
        for (int index = 0; index < segments.length; index++) {
            String segment = segments[index];
            if (!BSSID_SEGMENT_PATTERN.matcher(segment).matches()) {
                return null;
            }
            if (index > 0) {
                normalized.append(':');
            }
            // 兼容部分系统省略每段前导零的返回格式。
            if (segment.length() == NumberConstants.ONE) {
                normalized.append('0');
            }
            normalized.append(segment.toUpperCase(Locale.ROOT));
        }
        String result = normalized.toString();
        return INVALID_BSSID.contains(result) ? null : result;
    }

    /**
     * 获取有效BSSID，无效时抛出统一业务异常。
     *
     * @param bssid 原始BSSID
     * @return 规范化BSSID
     */
    public static String requireValidBssid(String bssid) {
        String normalized = normalizeBssid(bssid);
        if (normalized == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_WIFI_BSSID_INVALID);
        }
        return normalized;
    }

    /**
     * 判断SSID是否有效，空白和系统未知占位名称均不可用。
     *
     * @param ssid 原始SSID
     * @return 是否有效
     */
    public static boolean isValidSsid(String ssid) {
        return StrUtil.isNotBlank(ssid) && !UNKNOWN_SSID.equalsIgnoreCase(ssid.trim());
    }

    /**
     * 校验SSID，无效时抛出统一业务异常。
     *
     * @param ssid 原始SSID
     */
    public static void requireValidSsid(String ssid) {
        if (!isValidSsid(ssid)) {
            throw new ServiceException(HrErrorCode.HR_ATT_WIFI_SSID_INVALID);
        }
    }
}
