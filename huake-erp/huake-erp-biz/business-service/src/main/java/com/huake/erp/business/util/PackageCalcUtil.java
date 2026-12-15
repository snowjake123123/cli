package com.huake.erp.business.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 包装数量计算工具
 * 包装数 = 数量/内装数量 向上取整；包装毛重 = 包装数 × 单件包装毛重；总体积 = 包装数 × 单件体积
 * 数量、内装数量(<=0)、单件值(毛重/体积)任一无效时结果为 null，打印显示为空
 *
 * @author heyangyang
 * @since 2026-09-30
 */
public final class PackageCalcUtil {

    private PackageCalcUtil() {
        throw new UnsupportedOperationException("Utility class, cannot be instantiated");
    }

    /**
     * 计算包装数：数量/内装数量，向上取整
     *
     * @param quantity     单据数量
     * @param packageCount 内装数量
     * @return 包装数；数量或内装数量为空、内装数量<=0 时返回 null
     */
    public static Integer calcPackageNum(BigDecimal quantity, BigDecimal packageCount) {
        if (Objects.isNull(quantity) || Objects.isNull(packageCount)
                || packageCount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return quantity.divide(packageCount, 0, RoundingMode.CEILING).intValue();
    }

    /**
     * 计算包装毛重：包装数 × 单件包装毛重，包装数 = 数量/内装数量 向上取整
     *
     * @param quantity               单据数量
     * @param packageCount           内装数量
     * @param unitPackageGrossWeight 单件包装毛重
     * @return 包装毛重；数量、内装数量、单件包装毛重任一无效时返回 null
     */
    public static BigDecimal calcPackageGrossWeight(BigDecimal quantity, BigDecimal packageCount,
                                                    BigDecimal unitPackageGrossWeight) {
        Integer packageNum = calcPackageNum(quantity, packageCount);
        if (Objects.isNull(packageNum) || Objects.isNull(unitPackageGrossWeight)) {
            return null;
        }
        return BigDecimal.valueOf(packageNum).multiply(unitPackageGrossWeight);
    }

    /**
     * 计算总体积：包装数 × 单件体积，包装数 = 数量/内装数量 向上取整
     *
     * @param quantity     单据数量
     * @param packageCount 内装数量
     * @param unitVolume   单件体积
     * @return 总体积；数量、内装数量、单件体积任一无效时返回 null
     */
    public static BigDecimal calcTotalVolume(BigDecimal quantity, BigDecimal packageCount, BigDecimal unitVolume) {
        Integer packageNum = calcPackageNum(quantity, packageCount);
        if (Objects.isNull(packageNum) || Objects.isNull(unitVolume)) {
            return null;
        }
        return BigDecimal.valueOf(packageNum).multiply(unitVolume);
    }
}
