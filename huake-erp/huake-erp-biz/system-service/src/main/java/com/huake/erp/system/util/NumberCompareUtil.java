package com.huake.erp.system.util;

import com.huake.erp.model.base.constants.NumberConstants;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 数字比较工具类
 *
 * @author heyangyang
 * @since 2026-05-09
 */

public class NumberCompareUtil {


    /**
     * 校验数量不为空且大于0
     *
     * @param nums 校验的数量列表
     */
    public static boolean isGreaterThanZero(Object... nums) {
        for (Object num : nums) {
            if (Objects.isNull(num)) {
                return false;
            }
            if (num instanceof BigDecimal numTmp) {
                if (numTmp.compareTo(BigDecimal.ZERO) <= 0) {
                    return false;
                }
            }
            if (num instanceof Long numTmp) {
                if (numTmp.compareTo(NumberConstants.LONG_ZERO) <= 0) {
                    return false;
                }
            }
        }
        return true;
    }

}
