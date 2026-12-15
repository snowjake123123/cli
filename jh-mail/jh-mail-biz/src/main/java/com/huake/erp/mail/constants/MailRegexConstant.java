package com.huake.erp.mail.constants;


import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 邮件正则表达式常量
 *
 * @author xiaokang
 * @since 2025-09-02
 */
public class MailRegexConstant {

    public static final String REGEX_CHARSET = ";\\s*charset=([^;]+)";

    public static void main(String[] args) {
        System.out.println(getCharsetFromContentType("text/html; charset=gb2312\\r\\n"));
    }

    public static String getCharsetFromContentType(String contentType) {
        if (contentType != null) {
            Pattern pattern = Pattern.compile(";\\s*charset=([^;]+)", Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(contentType);
            if (matcher.find()) {
                String charset = matcher.group(1).trim();
                // 去掉可能的引号、换行符、制表符
                charset = charset.replaceAll("[\"'\r\n\t]", "").toUpperCase();

                // 特殊情况兼容
                if (charset.startsWith("GB2312")) {
                    return "GBK";
                }
                if (charset.equalsIgnoreCase("unicode")) {
                    return StandardCharsets.UTF_8.name();
                }
                return charset;
            }
        }
        return StandardCharsets.UTF_8.name();
    }
}
