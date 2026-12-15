package com.huake.erp.report.util;

import com.huake.erp.model.base.constants.NumberConstants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 比例换算工具类
 *
 * @author heyangyang
 * @since 2024-11-01
 */
public class RateUtil {

    /**
     * (当前数据 - 历史数据) / 历史数据 计算汇率
     *
     * @param currencyNumber 当前数据
     * @param oldNumber      历史数据
     * @return 汇率  整数 表示正增长  负数表示负增长 0 表示没有增长 null 表示无法计算
     */
    public static BigDecimal convertSubtractToRate(BigDecimal currencyNumber, BigDecimal oldNumber) {
        if (Objects.isNull(oldNumber) || Objects.isNull(currencyNumber) || oldNumber.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        // todo 百分比不进行格式化
        return currencyNumber.subtract(oldNumber).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                .divide(oldNumber, NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    /**
     * (当前数据 - 历史数据) / 历史数据 计算汇率
     *
     * @param currencyNumber 当前数据
     * @param oldNumber      历史数据
     * @return 汇率  整数 表示正增长  负数表示负增长 0 表示没有增长 null 表示无法计算
     */
    public static BigDecimal convertSubtractToRate(Integer currencyNumber, Integer oldNumber) {
        if (Objects.isNull(oldNumber) || Objects.isNull(currencyNumber) || oldNumber.equals(NumberConstants.ZERO)) {
            return null;
        }
        // todo 百分比不进行格式化
        return new BigDecimal(currencyNumber).subtract(new BigDecimal(oldNumber)).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                .divide(new BigDecimal(oldNumber), NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    /**
     * 当前数据 / 总数据  计算百分比
     *
     * @param currencyNumber 当前数据
     * @param totalNumber    总数据
     */
    public static BigDecimal convertRate(BigDecimal currencyNumber, BigDecimal totalNumber) {
        if (Objects.isNull(currencyNumber) || Objects.isNull(totalNumber) || totalNumber.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return currencyNumber.multiply(NumberConstants.DECIMAL_ONE_HUNDRED).divide(totalNumber, NumberConstants.TWO, RoundingMode.HALF_UP);
    }

}
