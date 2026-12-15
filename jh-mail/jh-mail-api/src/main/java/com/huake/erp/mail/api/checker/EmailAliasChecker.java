package com.huake.erp.mail.api.checker;

import cn.hutool.core.text.CharSequenceUtil;

/**
 * 邮箱别名检查器
 *
 * @author xiaokang
 * @since 2024-02-19
 */
public class EmailAliasChecker {

    /**
     * 判断发件人和回复地址是否一样
     *
     * @param fromAddress  发件人地址
     * @param replyAddress 回复地址
     * @return 如果两个邮箱地址属于同一个邮箱账户，则返回true；否则返回false
     */
    public static boolean isSameEmailAccount(String fromAddress, String replyAddress) {
        if (CharSequenceUtil.isBlank(fromAddress)) {
            return false;
        }
        if (CharSequenceUtil.isBlank(replyAddress)) {
            return true;
        }
        // 清除邮箱地址中的别名部分
        String formatSourceEmail = clearAlias(fromAddress);
        String formatTargetEmail = clearAlias(replyAddress);
        // 判断两个邮箱地址是否相等
        return formatSourceEmail.equals(formatTargetEmail);
    }

    /**
     * 清除邮箱中的别名部分
     *
     * @param email 邮箱地址
     * @return 清除别名后的邮箱地址
     */
    private static String clearAlias(String email) {
        // 去掉所有 < >
        if (email.contains("<")) {
            String[] username = email.split("<");
            String domain = username[1];
            if (domain.contains(">")) {
                String[] account = domain.split(">");
                return account[0];
            }
        }
        return email;
    }


    public static void main(String[] args) {
        String a = "feedback@service.alibaba.com";
        String b = "Joshua Kasirye <kasiryejoshua93@gmail.com>";
        isSameEmailAccount(a, b);
    }

}
