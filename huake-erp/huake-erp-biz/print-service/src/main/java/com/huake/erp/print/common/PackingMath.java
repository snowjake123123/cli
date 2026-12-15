package com.huake.erp.print.common;

import cn.hutool.core.text.CharSequenceUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 装箱明细的公共算法（报关单证装箱单、拣配包装单共用，2026-11-07）：包裹组的箱号段、箱规、体积
 *
 * @author kian
 * @since 2026-11-07
 */
public final class PackingMath {

    private static final BigDecimal CM3_PER_M3 = new BigDecimal(1_000_000);

    private PackingMath() {
    }

    /**
     * 箱号段：从 first 起连续 copies 箱，例如 1-10；一箱时只写一个号；没有箱数时为空
     *
     * @param first  起始箱号
     * @param copies 箱数
     * @return 箱号段
     */
    public static String cartonNo(int first, int copies) {
        if (copies <= 0) {
            return null;
        }
        return copies == 1 ? String.valueOf(first) : first + "-" + (first + copies - 1);
    }

    /**
     * 箱规：长×宽×高（cm），任一为空时为空
     *
     * @param length 长
     * @param width  宽
     * @param height 高
     * @return 箱规
     */
    public static String size(BigDecimal length, BigDecimal width, BigDecimal height) {
        if (length == null || width == null || height == null) {
            return null;
        }
        return CharSequenceUtil.join("×", plain(length), plain(width), plain(height));
    }

    /**
     * 一组箱子的总体积（m³，三位小数）：长×宽×高（cm）× 箱数 ÷ 1000000；尺寸不全或没有箱数时为空
     *
     * @param length 长
     * @param width  宽
     * @param height 高
     * @param copies 箱数
     * @return 体积
     */
    public static BigDecimal volume(BigDecimal length, BigDecimal width, BigDecimal height, int copies) {
        if (length == null || width == null || height == null || copies <= 0) {
            return null;
        }
        return length.multiply(width).multiply(height).multiply(BigDecimal.valueOf(copies)).divide(CM3_PER_M3, 3, RoundingMode.HALF_UP);
    }

    private static String plain(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
