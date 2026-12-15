package com.huake.erp.common.tools.util;


import cn.hutool.core.text.StrPool;
import cn.hutool.extra.pinyin.PinyinUtil;
import org.apache.commons.lang3.StringUtils;

/**
 * 拼音工具
 *
 * @author kimi
 * @since 2023-07-20
 **/
public final class HuakePingYinUtil {

    private HuakePingYinUtil() {
    }

    /**
     * 提取每个汉字的首字母(大写)
     *
     * @param str 字符串
     * @return 首字母(大写)
     */
    public static String getPinYinHeadChar(String str) {
        if (isNull(str)) {
            return "";
        }
        StringBuilder convert = new StringBuilder();
        for (int j = 0; j < str.length(); j++) {
            char word = str.charAt(j);
            // 提取汉字的首字母
            String[] pinyinArray = PinyinUtil.getPinyin(word).split(StrPool.COMMA);
            convert.append(pinyinArray[0].charAt(0));
        }

        convert = new StringBuilder(string2AllTrim(convert.toString()));
        return convert.toString().toUpperCase();
    }

    /**
     * 判断字符串是否为空
     *
     * @param strData 字符串
     * @return 是否为空
     */

    public static boolean isNull(Object strData) {
        return strData == null || String.valueOf(strData).trim().equals("");
    }

    /**
     * 去掉字符串包含的所有空格
     *
     * @param value value
     * @return String
     */
    public static String string2AllTrim(String value) {
        if (isNull(value)) {
            return "";
        }
        return value.trim().replace(" ", "");
    }

    /**
     * 字符串指定的位数添加字符串
     *
     * @param symbol
     * @return str value
     */
    public static String addToEveryCharacters(String symbol, String str, Integer digit) {
        if (StringUtils.isEmpty(str) || null == digit) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i += digit) {
            if (i > 0) {
                sb.append(symbol);
            }
            if (i + digit <= str.length()) {
                sb.append(str.substring(i, i + digit));
            } else {
                sb.append(str.substring(i));
            }
        }
        return sb.toString();
    }

}
