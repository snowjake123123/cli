package com.huake.erp.common.tools.util;

/**
 * 数字转大写文字
 *
 * @author heyangyang
 * @since 2025-03-08
 */
public class NumberToChineseUtil {

    /**
     * 数字对应的汉字
     */
    private static final char[] CHINESE_NUMS = {'零', '一', '二', '三', '四', '五', '六', '七', '八', '九'};

    /**
     * 将数字转换为汉字
     *
     * @param number 需要转换的数字
     * @return 转换后的数字
     */
    public static String convertNumberToChinese(Integer number) {
        String numberStr = String.valueOf(number);
        StringBuilder chineseStr = new StringBuilder();
        for (char digit : numberStr.toCharArray()) {
            chineseStr.append(convertDigitToChinese(digit));
        }
        return chineseStr.toString();
    }

    /**
     * 逐个进行转换
     *
     * @param digit 需要转化你的数字
     * @return 转换后的数字
     */
    private static char convertDigitToChinese(char digit) {
        if (digit >= '0' && digit <= '9') {
            return CHINESE_NUMS[digit - '0'];
        } else {
            throw new IllegalArgumentException("输入必须是0-9之间的数字");
        }
    }


}
