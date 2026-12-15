package com.huake.erp.mail.util;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 邮件头解码工具类
 *
 * @author xiaokang
 * @since 2025-09-02
 */
public class MailHeaderDecode {

    private static final Pattern B_ENCODED_PATTERN = Pattern.compile("=\\?utf-8\\?B\\?([A-Za-z0-9+/=]+)\\?=", Pattern.CASE_INSENSITIVE);
    private static final Pattern Q_ENCODED_PATTERN = Pattern.compile("=\\?utf-8\\?Q\\?([^\\?]+)\\?=", Pattern.CASE_INSENSITIVE);

    public static String decodeEncodedWords(String text) {
        // 先处理B编码
        text = decodeBEncodedWords(text);
        // 再处理Q编码
        text = decodeQEncodedWords(text);
        return text;
    }

    private static String decodeBEncodedWords(String text) {
        Matcher matcher = B_ENCODED_PATTERN.matcher(text);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        List<String> base64Parts = new ArrayList<>();

        while (matcher.find()) {
            // 添加非编码部分
            result.append(text, lastEnd, matcher.start());

            // 收集当前的base64部分
            base64Parts.add(matcher.group(1));

            // 检查下一个是否紧跟着 Base64 encoded-word
            int nextStart = matcher.end();
            if (nextStart >= text.length() || !text.substring(nextStart).matches("^\\s*=\\?utf-8\\?B\\?.*")) {
                // 下一个不是连续 encoded-word，解码当前收集的 Base64 部分
                decodeAndAppend(result, base64Parts);
                base64Parts.clear();
            }
            lastEnd = matcher.end();
        }

        // 处理剩余的Base64部分
        if (!base64Parts.isEmpty()) {
            decodeAndAppend(result, base64Parts);
        }

        // 添加剩余的文本
        result.append(text.substring(lastEnd));
        return result.toString();
    }

    private static String decodeQEncodedWords(String text) {
        Matcher matcher = Q_ENCODED_PATTERN.matcher(text);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            // 添加非编码部分
            result.append(text, lastEnd, matcher.start());

            // 解码Q编码部分
            String qEncodedPart = matcher.group(1);
            try {
                String decoded = decodeQuotedPrintable(qEncodedPart);
                result.append(decoded);
            } catch (Exception e) {
                // 解码失败，保留原文
                result.append(matcher.group(0));
            }

            lastEnd = matcher.end();
        }

        // 添加剩余的文本
        result.append(text.substring(lastEnd));
        return result.toString();
    }

    private static void decodeAndAppend(StringBuilder result, List<String> base64Parts) {
        if (base64Parts.isEmpty()) {
            return;
        }

        try {
            // 先分别解码每个Base64部分，然后合并字节数组
            List<byte[]> decodedParts = new ArrayList<>();
            int totalLength = 0;

            for (String part : base64Parts) {
                try {
                    byte[] decoded = Base64.getDecoder().decode(part);
                    decodedParts.add(decoded);
                    totalLength += decoded.length;
                } catch (Exception e) {
                    // 单个解码失败，保留原文
                    result.append("=?utf-8?B?").append(part).append("?=");
                    return;
                }
            }

            // 合并所有字节数组
            byte[] mergedBytes = new byte[totalLength];
            int offset = 0;
            for (byte[] decoded : decodedParts) {
                System.arraycopy(decoded, 0, mergedBytes, offset, decoded.length);
                offset += decoded.length;
            }

            // 将合并后的字节数组解码为UTF-8字符串
            result.append(new String(mergedBytes, StandardCharsets.UTF_8));

        } catch (Exception e) {
            // 完全失败时，保留原文
            for (String part : base64Parts) {
                result.append("=?utf-8?B?").append(part).append("?=");
            }
        }
    }

    /**
     * 解码Quoted-Printable编码
     *
     * @param qpString Q编码的字符串
     * @return 解码后的字符串
     */
    private static String decodeQuotedPrintable(String qpString) throws UnsupportedEncodingException {
        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < qpString.length()) {
            char c = qpString.charAt(i);
            if (c == '=') {
                if (i + 2 < qpString.length()) {
                    // 获取十六进制字符
                    String hex = qpString.substring(i + 1, i + 3);
                    try {
                        int value = Integer.parseInt(hex, 16);
                        result.append((char) value);
                        i += 3;
                    } catch (NumberFormatException e) {
                        // 不是有效的十六进制，保留原字符
                        result.append(c);
                        i++;
                    }
                } else {
                    result.append(c);
                    i++;
                }
            } else if (c == '_') {
                // 下划线在Q编码中表示空格
                result.append(' ');
                i++;
            } else {
                result.append(c);
                i++;
            }
        }

        // 将结果按UTF-8解码
        return new String(result.toString().getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) {
        // 测试B编码
        System.out.println("=== B编码测试 ===");
        String encoded = "=?utf-8?B?57O757uf6YCa55+l77ya5oKo55qE6YKu566x5a+G56CB5Q==?= =?utf-8?B?rZjlnKjlronlhajpo47pmanvvIzor7flsL3lv6vkv67mlLk=?=";
        System.out.println("原始编码: " + encoded);
        System.out.println("解码结果: " + decodeEncodedWords(encoded));

        String test1 = "=?utf-8?B?5L2g5aW9?=";
        System.out.println("\n测试1: " + test1);
        System.out.println("解码结果: " + decodeEncodedWords(test1));

        String test2 = "Hello =?utf-8?B?5L2g5aW9?= World";
        System.out.println("\n测试2: " + test2);
        System.out.println("解码结果: " + decodeEncodedWords(test2));

        // 测试Q编码
        System.out.println("\n=== Q编码测试 ===");
        String qTest1 = "=?utf-8?Q?=E4=BD=A0=E5=A5=BD?="; // "你好"
        System.out.println("Q编码测试1: " + qTest1);
        System.out.println("解码结果: " + decodeEncodedWords(qTest1));

        String qTest2 = "=?utf-8?Q?Hello_World?="; // "Hello World"
        System.out.println("\nQ编码测试2: " + qTest2);
        System.out.println("解码结果: " + decodeEncodedWords(qTest2));

        String qTest3 = "=?utf-8?Q?=E7=B3=BB=E7=BB=9F=E9=80=9A=E7=9F=A5?="; // "系统通知"
        System.out.println("\nQ编码测试3: " + qTest3);
        System.out.println("解码结果: " + decodeEncodedWords(qTest3));

        // 混合编码测试
        System.out.println("\n=== 混合编码测试 ===");
        String mixedTest = "=?utf-8?B?5L2g5aW9?= =?utf-8?Q?_World?=";
        System.out.println("混合编码: " + mixedTest);
        System.out.println("解码结果: " + decodeEncodedWords(mixedTest));
    }
}