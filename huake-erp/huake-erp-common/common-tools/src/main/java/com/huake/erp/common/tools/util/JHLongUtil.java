package com.huake.erp.common.tools.util;

/**
 * Long类型工具类
 *
 * @author 杨海生
 * @since 2026-04-02
 */
public final class JHLongUtil {

    private JHLongUtil() {
    }

    /**
     * 判断Long值不为null且不为0
     *
     * @param value 待判断的值
     * @return true：不为null且不为0
     */
    public static boolean isNotNullOrZero(Long value) {
        return value != null && value != 0L;
    }

    /**
     * 判断Long值为null或为0
     *
     * @param value 待判断的值
     * @return true：为null或为0
     */
    public static boolean isNullOrZero(Long value) {
        return value == null || value == 0L;
    }

    /**
     * 判断Long值不为null且大于0
     *
     * @param value 待判断的值
     * @return true：不为null且大于0
     */
    public static boolean isPositive(Long value) {
        return value != null && value > 0L;
    }

    /**
     * 安全获取Long值，为null时返回0
     *
     * @param value 待处理的值
     * @return Long值，null时返回0
     */
    public static long safeValue(Long value) {
        return value == null ? 0L : value;
    }
}
