package com.huake.erp.edm.utils;

import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/**
 * 将百分比字符串转换成 BigDecimal 数值
 *
 * @author xiaokang
 * @since 2026-04-03
 */
public class PercentUtils {

    /**
     * 将百分比字符串转换成 BigDecimal 数值
     * 例如："10%" → 10
     * 例如："35.5%" → 35.5
     * 例如："0%" → 0
     *
     * @param percentStr 带百分号的字符串
     * @return 去掉%后的数值
     */
    public static BigDecimal percentToBigDecimal(String percentStr) {
        // 1. 空值处理
        if (!StringUtils.hasText(percentStr)) {
            return BigDecimal.ZERO;
        }

        try {
            // 2. 去掉百分号
            String numberStr = percentStr.replace("%", "").trim();

            // 3. 转换成 BigDecimal
            return new BigDecimal(numberStr);
        } catch (Exception e) {
            // 格式异常返回0
            return BigDecimal.ZERO;
        }
    }
}