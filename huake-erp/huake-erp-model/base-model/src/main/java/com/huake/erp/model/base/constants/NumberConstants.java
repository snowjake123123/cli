package com.huake.erp.model.base.constants;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 常用数字常量
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-14
 */
public final class NumberConstants {

    /**
     * Integer 类型
     */
    public static final Integer INTEGER_ZERO = 0;
    public static final Integer INTEGER_ONE = 1;
    public static final Integer INTEGER_TWO = 2;
    public static final Integer INTEGER_THREE = 3;
    public static final Integer INTEGER_FOUR = 4;
    public static final Integer INTEGER_FIVE = 5;
    public static final Integer INTEGER_SIX = 6;
    public static final Integer INTEGER_SEVEN = 7;
    public static final Integer INTEGER_EIGHT = 8;

    /**
     * int 类型
     */
    public static final int MINUS_THREE_HUNDRED_AND_SIXTY_FIVE = -365;
    public static final int MINUS_ONE = -1;
    public static final int ZERO = 0;
    public static final int ONE = 1;
    public static final int TWO = 2;
    public static final int THREE = 3;
    public static final int FOUR = 4;
    public static final int FIVE = 5;
    public static final int SIX = 6;
    public static final int SEVEN = 7;
    public static final int EIGHT = 8;
    public static final int NINE = 9;
    public static final int TEN = 10;
    public static final int ELEVEN = 11;
    public static final int TWELVE = 12;
    public static final int FIFTEEN = 15;
    public static final int EIGHTEEN = 18;
    public static final int TWENTY = 20;
    public static final int TWENTY_FOUR = 24;
    public static final int TWENTY_FIVE = 25;
    public static final int MINUS_THIRTY = -30;
    public static final int MINUS_THREE = -3;
    public static final int MINUS_NINETY = -90;

    public static final int THIRTY = 30;
    public static final int NINETY = 90;
    public static final int ONE_HUNDRED_EIGHTY = 180;
    public static final int THREE_HUNDRED_AND_SIXTY_FIVE = 365;
    public static final int THIRTY_TWO = 32;
    public static final int TWO_THOUSAND = 2000;
    public static final int FIVE_THOUSAND = 5000;
    public static final int TEN_THOUSAND = 10000;
    public static final int FIFTY_THOUSAND = 50000;
    public static final int FIFTY = 50;
    public static final int SIXTY = 60;
    public static final int SIXTY_FOUR = 64;

    public static final int ONE_HUNDRED = 100;
    public static final int TWO_HUNDRED = 200;
    public static final int FIFTY_FIVE = 255;
    public static final int THREE_HUNDRED = 300;
    public static final int FIVE_HUNDRED = 500;
    public static final int THREE_THOUSAND = 3000;
    public static final int FOUR_THOUSAND = 4000;
    public static final int NINE_HUNDRED_AND_NINETY_NINE = 999;
    public static final int ONE_THOUSAND = 1000;
    public static final int HALF_HOURS_SECONDS = 1800;
    public static final int SIX_HUNDRED = 600;

    public static final int ONE_HOURS_SECONDS = 3600;
    public static final int ONE_DAY_SECONDS = 86400;

    /**
     * double 类型
     */
    public static final double DOUBLE_ONE_DOT_ZERO_THREE = 1.03;
    public static final double DOUBLE_ZERO_DOT_THREE = 0.03;
    public static final double DOUBLE_ZERO = 0.0;

    /**
     * Long 类型
     */
    public static final Long LONG_ZERO = 0L;
    public static final Long LONG_ONE = 1L;
    public static final Long LONG_MINUS_ONE = -1L;
    public static final Long LONG_MINUS_TWO = -2L;
    public static final Long LONG_TWO = 2L;
    public static final Long LONG_THREE = 3L;
    public static final Long LONG_FIVE = 5L;
    public static final Long LONG_SIX = 6L;
    public static final Long LONG_TEN = 10L;
    public static final Long LONG_FIFTY = 50L;
    public static final Long LONG_MINUS_TEN = -10L;
    public static final Long LONG_MINUS_ELEVEN = -11L;
    public static final Long LONG_SIX_HUNDRED = 600L;
    public static final Long LONG_THOUSAND = 1000L;

    /**
     * BigDecimal 类型
     */
    public static final BigDecimal DECIMAL_FIVE = BigDecimal.valueOf(5);
    public static final BigDecimal DECIMAL_ONE_HUNDRED = BigDecimal.valueOf(100);
    public static final BigDecimal DECIMAL_TEN_THOUSAND = BigDecimal.valueOf(10000);
    public static final BigDecimal DECIMAL_ONE_HUNDRED_THOUSAND = BigDecimal.valueOf(100000);
    public static final BigDecimal DECIMAL_ONE_BILLION = BigDecimal.valueOf(1000000000);
    public static final BigDecimal DECIMAL_MINUS_NINETY_NINE = BigDecimal.valueOf(-99);

    /**
     * String 类型
     */
    public static final String STR_MIN_AMOUNT = "0.01";
    public static final String STR_MAX_AMOUNT = "9999999999.99";

    private NumberConstants() {
    }

    /**
     * 生成数字集合
     *
     * @param total      总数
     * @param groupSize  每组大小
     * @param descending 是否递减生成
     * @return 分组后的数字集合列表
     */
    public static List<List<Integer>> generateGroups(int total, int groupSize, boolean descending) {
        List<List<Integer>> result = new ArrayList<>();

        // 计算需要的组数
        int groupCount = (int) Math.ceil((double) total / groupSize);

        // 生成每个组的数字
        for (int i = 0; i < groupCount; i++) {
            List<Integer> group = new ArrayList<>();

            if (descending) {
                // 递减生成：从每组的最大值开始递减
                int start = total - i * groupSize;
                int end = Math.max(start - groupSize + 1, 1);

                for (int j = start; j >= end; j--) {
                    group.add(j);
                }
            } else {
                // 递增生成：从每组的最小值开始递增
                int start = i * groupSize + 1;
                int end = Math.min(start + groupSize - 1, total);

                for (int j = start; j <= end; j++) {
                    group.add(j);
                }
            }

            result.add(group);
        }

        return result;
    }

}
