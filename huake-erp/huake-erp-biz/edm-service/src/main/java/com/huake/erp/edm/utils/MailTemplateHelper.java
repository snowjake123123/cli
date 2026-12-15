package com.huake.erp.edm.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MailTemplateHelper {

    private static final String PLACEHOLDER_PREFIX = "\\{\\{([a-zA-Z0-9_.]+)\\}\\}";

    /**
     * 替换邮件模板中的占位符
     *
     * @param template 邮件模板内容
     * @param dataMap  占位符及其对应的数据
     * @return 替换后的邮件内容
     */
    public static String replacePlaceholders(String template, Map<String, String> dataMap) {
        // 创建正则表达式模式，匹配{{ placeholder }}
        Pattern pattern = Pattern.compile(PLACEHOLDER_PREFIX);

        // 使用正则表达式匹配模板内容ss
        Matcher matcher = pattern.matcher(template);

        // StringBuffer用于存储替换后的内容
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            // 获取占位符名称
            String placeholder = matcher.group(1);
            // 替换占位符为预置数据
            String replacement = dataMap.get(placeholder);

            // 如果有预置数据，则替换，否则替换为空
            if (replacement != null) {
                matcher.appendReplacement(sb, replacement);
            } else {
                matcher.appendReplacement(sb, "");
            }
        }

        // 最后添加剩余的部分
        matcher.appendTail(sb);

        return sb.toString();
    }

    public static void main(String[] args) {
        // 邮件模板
        String template = "您好，{{CONTACT_NAME}}。感谢您的购买，您的订单号是{{TEMP.CONTACT_NAME}}。";

        // 占位符预置数据
        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("CONTACT_NAME", "张三");
        dataMap.put("TEMP.CONTACT_NAME", "123456789");

        // 替换占位符
        String replacedTemplate = replacePlaceholders(template, dataMap);

        // 输出替换后的邮件内容
        System.out.println(replacedTemplate);
    }
}
