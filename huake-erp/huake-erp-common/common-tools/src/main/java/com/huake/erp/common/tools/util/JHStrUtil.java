package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 字符处理工具
 *
 * @author kimi
 * @since 2025-10-30
 **/
public class JHStrUtil {
    // 预编译正则表达式（提高性能）
    private static final Pattern VALID_PATTERN = Pattern.compile("^[a-zA-Z0-9@._ -]+$");


    public static String masking64(String str) {
        if (CharSequenceUtil.isBlank(str)) {
            return str;
        }
        String regex = "(\\d{6})(\\d+)(\\d{4})";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(str);
        return matcher.replaceAll(match -> {
            // 获取中间匹配到的数字
            String middleDigits = match.group(2);
            // 生成对应长度的星号
            String stars = "*".repeat(middleDigits.length());
            // 返回替换后的字符串
            return match.group(1) + stars + match.group(3);
        });
    }

    /**
     * 校验字符串是否符合规则: <<仅可输入数字、字母、符号(@、.(点)、(下划线)、-(连字符)、空格)>>
     *
     * @param str 待校验的字符串
     * @return true：符合规则；false：不符合规则（包含非法字符或为空）
     */
    public static boolean isPhoneValid(String str) {
        // 若允许空字符串，可去掉 input.isEmpty() 判断
        if (str == null || str.isEmpty()) {
            return false; // 空字符串视为无效（根据需求调整）
        }
        return VALID_PATTERN.matcher(str).matches();
    }

    public static void main(String[] args) {
        System.out.println(masking64("610139110300011"));
        String[] testCases = {
                "abc123",          // 字母+数字 → 有效
                "user_name@163.com", // 包含@、.、_ → 有效
                "hello-world",     // 包含- → 有效
                "test case",       // 包含空格 → 有效
                "invalid#char",    // 包含#（非法符号）→ 无效
                "中文测试",         // 中文（非法字符）→ 无效
                "",                // 空字符串 → 无效（根据配置）
                null               // null → 无效
        };

        for (String test : testCases) {
            System.out.printf("字符串 '%s' 校验结果：%s%n",
                    test == null ? "null" : test,
                    isPhoneValid(test) ? "有效" : "无效");
        }
    }
}
