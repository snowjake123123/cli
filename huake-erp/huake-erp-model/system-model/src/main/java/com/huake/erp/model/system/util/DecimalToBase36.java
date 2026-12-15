package com.huake.erp.model.system.util;

import java.math.BigInteger;

/**
 * 36进制数字工具类
 *
 * @author xiaokang
 * @since 2025-06-11
 */
public class DecimalToBase36 {
    private static final String CHARSET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static String fillWithZero(int num, int digits) {
        return String.format("%0" + digits + "d", num);
    }

    public static String decimalToBase36(int num, int digits) {
        if (num == 0) {
            return "0".repeat(digits);
        }
        StringBuilder result = new StringBuilder();
        while (num > 0) {
            int remainder = num % 36;
            result.insert(0, CHARSET.charAt(remainder));
            num = num / 36;
        }
        // 补零操作
        while (result.length() < digits) {
            result.insert(0, '0');
        }
        return result.toString();
    }

    public static String decimalFillZero(Long num, int digits) {
        StringBuilder result = new StringBuilder(num + "");
        // 补零操作
        while (result.length() < digits) {
            result.insert(0, '0');
        }
        return result.toString();
    }

    /**
     * 获取指定位数的最大10进制数字
     *
     * @param digits 位数
     * @return 最大数字
     */
    public static long get10MaxNumber(int digits) {
        if (digits <= 0) {
            throw new IllegalArgumentException("位数必须为正整数");
        }
        return (long) Math.pow(10, digits) - 1;
    }

    /**
     * 获取指定位数的36进制最大值
     *
     * @param digits 位数
     * @return 36进制最大值的字符串表示
     */
    public static String get36MaxValue(int digits) {
        if (digits <= 0) {
            throw new IllegalArgumentException("位数必须大于0");
        }

        // 生成digits个'Z'字符
        return "Z".repeat(digits);
    }

    /**
     * 获取指定位数的36进制最大值对应的十进制值
     *
     * @param digits 位数
     * @return 十进制值
     */
    public static BigInteger getMaxValueAsDecimal(int digits) {
        String maxValue = get36MaxValue(digits);
        return new BigInteger(maxValue, 36);
    }

    /**
     * 验证方法：使用公式计算36^n - 1
     */
    public static BigInteger calculateMaxValue(int digits) {
        return BigInteger.valueOf(36).pow(digits).subtract(BigInteger.ONE);
    }

    public static void main(String[] args) {

//        System.out.println(DateUtil.parse("20250101", DatePattern.NORM_DATETIME_PATTERN));

//        System.out.println(fillWithZero(1, 3));
//
//        List<String> list = new ArrayList<>();
//        list.add("100");
//        list.add("019");
//        System.out.println(Arrays.toString(list.toArray()));
//
//        System.out.println(decimalFillZero(1L, 3));
        System.out.println(get10MaxNumber(2));
//        System.out.println(getMaxValueAsDecimal(2));
//        System.out.println(get10MaxNumber(5));
//        System.out.println(getMaxValueAsDecimal(5));
//        System.out.println(get10MaxNumber(9));
//        System.out.println(getMaxValueAsDecimal(9));
//
//        System.out.println(decimalToBase36(1, 3)); // 输出 '0RS'
//        System.out.println(decimalToBase36(1000, 4)); // 输出 '00RS'
//        System.out.println(decimalToBase36(46655, 3)); // 输出 '100'
//
        System.out.println("---------------------------------------");

        int[] testDigits = {1};

        for (int digits : testDigits) {
            String maxBase36 = get36MaxValue(digits);
            BigInteger decimalValue = getMaxValueAsDecimal(digits);
            BigInteger calculatedValue = calculateMaxValue(digits);

            System.out.println(digits + "位36进制最大值: " + maxBase36);
            System.out.println("对应的十进制值: " + decimalValue);
            System.out.println("验证结果: " + decimalValue.equals(calculatedValue));

            for (int i = 0; i < decimalValue.intValue(); i++) {
                System.out.println(decimalToBase36(i, digits));
            }
        }


    }
}
