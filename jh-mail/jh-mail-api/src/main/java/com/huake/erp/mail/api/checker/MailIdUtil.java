package com.huake.erp.mail.api.checker;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import org.apache.commons.lang3.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 邮件id工具类
 *
 * @author heyangyang
 * @since 2024-03-03
 */
public class MailIdUtil {

    private static final String REGEX = "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+(?:\\.[A-Za-z]{2,})?\\b";

    /**
     * 处理邮件id 将特殊邮件 处理为正常邮件 如将 chandao <chandao@ideerso.com>  抽离为 chandao@ideerso.com
     *
     * @param mailList 多邮箱地址
     * @return 处理后的邮件信息
     */
    public static List<String> handleContactAddress(List<String> mailList) {
        Set<String> result = Sets.newHashSet();
        for (String mail : mailList) {
            String address = handleContactAddress(mail);
            if (CharSequenceUtil.isNotBlank(address)) {
                result.add(address);
            }
        }
        return Lists.newArrayList(result);
    }

    /**
     * 处理邮件id并格式化为小写
     *
     * @param mailList 多邮箱地址
     * @return 处理后的邮件信息
     */
    public static List<String> handleContactAddressWithNormalize(List<String> mailList) {
        List<String> address = handleContactAddress(mailList);
        Set<String> result = Sets.newHashSet();
        address.forEach(x -> result.add(normalizeEmail(x)));
        return Lists.newArrayList(result);
    }

    /**
     * 处理邮件id 将特殊邮件 处理为正常邮件 如将 chandao <chandao@ideerso.com>  抽离为 chandao@ideerso.com
     *
     * @param mail 多邮箱地址
     * @return 处理后的邮件信息
     */
    public static String handleContactAddress(String mail) {
        if (StringUtils.isBlank(mail)) {
            return StringUtils.EMPTY;
        }
        String regex = ".*<(.*)>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(mail);
        if (matcher.find()) {
            String group = matcher.group(1);
            if (CharSequenceUtil.isNotBlank(group)) {
                return CharSequenceUtil.trim(group);
            }
        }
        return mail;
    }

    /**
     * 获取邮件昵称
     *
     * @param mail 邮箱id
     * @return 邮箱昵称
     */
    public static String handleContactAlias(String mail) {
        if (StringUtils.isBlank(mail)) {
            return StringUtils.EMPTY;
        }
        String regex = "(.*)<";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(mail);
        if (matcher.find()) {
            String group = matcher.group(1);
            if (CharSequenceUtil.isNotBlank(group)) {
                return CharSequenceUtil.trim(group);
            }
        }
        return mail;
    }

    /**
     * 获取邮件域名地址
     *
     * @param mail 邮箱id
     * @return 邮箱地址
     */
    public static String handleContactDomain(String mail) {
        mail = handleContactAddress(mail);
        if (CharSequenceUtil.isBlank(mail) || !mail.contains("@")) {
            return "";
        }
        return mail.substring(mail.indexOf("@"));
    }

    /**
     * 验证提供的字符串是否是有效的电子邮件地址。
     *
     * @param email 待验证的电子邮件地址字符串。
     * @return 返回{@code true}如果提供的电子邮件地址格式有效，否则返回{@code false}。
     */
    public static boolean isEmail(String email) {
        return Validator.isEmail(handleContactAddress(email));
    }

    public static List<String> formatEmail(String sourceEmail) {
        if (CharSequenceUtil.isBlank(sourceEmail)) {
            return Lists.newArrayList();
        }
        Pattern pattern = Pattern.compile(REGEX);
        Matcher matcher = pattern.matcher(sourceEmail);

        Set<String> emails = new HashSet<>();
        while (matcher.find()) {
            emails.add(matcher.group());
        }
        if (CollUtil.isEmpty(emails)) {
            emails.add(sourceEmail);
        }
        return Lists.newArrayList(emails);
    }


    /**
     * 规范邮箱格式（去空格 + 小写）
     */
    public static String normalizeEmail(String email) {
        return Optional.ofNullable(email)
                .map(e -> e.trim().toLowerCase())
                .orElse("");
    }


    public static void main(String[] args) {
        String email = "postmaster@@localdomain";
        System.out.println(handleContactAddress(email));
        System.out.println(handleContactAlias(email));
        System.out.println(handleContactDomain(email));
        System.out.println(formatEmail(email));
        System.out.println(String.join(",", formatEmail("en_notification@made-IN-china.com <Made-in-china.com:;>, sunxk@made-in-china.com <Made-in-china.com:;>")));
    }


}
