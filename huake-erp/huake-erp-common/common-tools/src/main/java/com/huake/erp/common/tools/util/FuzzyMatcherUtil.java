package com.huake.erp.common.tools.util;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 模糊匹配工具类：用于判断一个字符串是否包含指定关键词的任意连续子串
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-19
 */
public final class FuzzyMatcherUtil {

    private FuzzyMatcherUtil() {
    }

    /**
     * 判断输入字符串是否包含关键词的任意连续子串（忽略空格）
     *
     * @param input   被检查的字符串
     * @param keyword 关键词（如："系统创建"）
     * @return 是否匹配
     */
    public static boolean isMatchIgnoreSpaces(String input, String keyword) {
        if (input == null || keyword == null || keyword.isEmpty()) {
            return false;
        }

        String cleanedInput = input.replaceAll("[\\s\\u3000]+", "");

        // 生成关键词的所有连续子串
        Set<String> substrings = generateAllSubstrings(keyword);

        // 检查输入是否是其中一个子串
        return substrings.contains(cleanedInput);
    }

    /**
     * 生成关键词的所有连续子串（单个字或组合）
     */
    private static Set<String> generateAllSubstrings(String word) {
        Set<String> substrings = new LinkedHashSet<>();
        for (int i = 0; i < word.length(); i++) {
            for (int j = i + 1; j <= word.length(); j++) {
                substrings.add(word.substring(i, j));
            }
        }
        return substrings;
    }

}
