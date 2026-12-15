package com.huake.erp.mail.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.github.promeg.pinyinhelper.Pinyin;

import java.util.HashMap;
import java.util.Map;

/**
 * 拼音工具类
 *
 * @author 杨海生
 * @since 2026-02-09
 */
public final class PinyinUtil {

    private PinyinUtil() {
    }

    static {
        // 注册多音字词典
        Pinyin.init(Pinyin.newConfig().with(new com.github.promeg.pinyinhelper.PinyinMapDict() {
            @Override
            public java.util.Map<String, String[]> mapping() {
                Map<String, String[]> map = new HashMap<>();
                map.put("禅道", new String[]{"CHAN", "DAO"});
                return map;
            }
        }));
    }

    /**
     * 判断是否包含中文字符
     *
     * @param str 字符串
     * @return 是否包含中文
     */
    public static boolean isChinese(String str) {
        if (CharSequenceUtil.isBlank(str)) {
            return false;
        }
        for (char c : str.toCharArray()) {
            if (Pinyin.isChinese(c)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取全拼（小写）
     * 输入: "王总" -> 输出: "wangzong"
     * 输入: "David Wang" -> 输出: "davidwang"
     * 输入: "禅道" -> 输出: "chandao"
     *
     * @param text 原始文本
     * @return 拼音全拼
     */
    public static String toPinyin(String text) {
        if (CharSequenceUtil.isBlank(text)) {
            return "";
        }
        // 使用类库的字符串转换方法，以支持多音字（如：禅道 -> CHANDAO）
        // 移除所有非字符内容(由转换逻辑决定，这里直接用空分隔符拼接)
        String pinyin = Pinyin.toPinyin(text, "");
        return pinyin.toLowerCase();
    }

    /**
     * 获取拼音首字母（小写）
     * 输入: "王总" -> 输出: "wz"
     * 输入: "David Wang" -> 输出: "dw"
     * 输入: "禅道" -> 输出: "cd"
     *
     * @param text 原始文本
     * @return 拼音首字母
     */
    public static String toPinyinFirstLetter(String text) {
        if (CharSequenceUtil.isBlank(text)) {
            return "";
        }
        // 使用空格作为分隔符获取拼音，以便后续分割处理
        String pinyinStr = Pinyin.toPinyin(text, " ");
        String[] parts = pinyinStr.split(" ");
        StringBuilder result = new StringBuilder();

        for (String part : parts) {
            if (CharSequenceUtil.isNotBlank(part)) {
                result.append(part.charAt(0));
            }
        }
        return result.toString().toLowerCase();
    }
}
