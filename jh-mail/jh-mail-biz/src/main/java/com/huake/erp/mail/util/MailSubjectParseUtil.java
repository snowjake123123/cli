package com.huake.erp.mail.util;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.extern.slf4j.Slf4j;

import javax.mail.internet.MimeUtility;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static cn.hutool.extra.pinyin.PinyinUtil.isChinese;

/**
 * 邮箱主题乱码解析器
 *
 * @author xiaokang
 * @since 2023-09-02
 */
@Slf4j
public final class MailSubjectParseUtil {

    private static final String REG = "\r\n\t";

    private static final Pattern PATTERN = Pattern.compile("\\s*|\t*|\r*|\n*");

    private MailSubjectParseUtil() {
    }

    public static String getSubject(String mataStr) {
        return subSubject(getSubjectOld(mataStr));
    }

    /**
     * 获得邮件主题
     *
     * @param mataStr 邮件内容
     * @return 解码后的邮件主题
     */
    @Deprecated(since = "1.0.0")
    public static String getSubjectOld(String mataStr) {
        String subject = "";
        if (mataStr.contains(REG)) {
            String[] arr = mataStr.split(REG);
            List<String> textList = new ArrayList<>();
            boolean flag = true;
            int subjectLength = arr.length;
            int index = 0;

            while (true) {
                String one;
                if (index >= subjectLength) {
                    if (flag) {
                        for (Iterator<String> item = textList.iterator(); item.hasNext(); subject += decodeText(one)) {
                            one = item.next();
                        }
                        return subSubject(subject);
                    }
                    break;
                }
                one = arr[index];
                one = one.trim();
                if (one.startsWith("=?") && one.endsWith("?=")) {
                    textList.add(one);
                } else {
                    flag = false;
                }
                ++index;
            }
        }
        if (mataStr.contains(REG)) {
            mataStr = mataStr.replace(REG, "");
        }

        if (mataStr.contains("\r\n")) {
            mataStr = mataStr.replace("\r\n", "");
        }
        String decodeText = decodeText(mataStr);
        return subSubject(decodeText);
    }

    /**
     * 对主题进行处理，如果主题长度超过300，则截取前300个字符并添加省略号
     *
     * @param subject 主题字符串
     * @return 处理后的主题字符串
     */
    private static String subSubject(String subject) {
        if (CharSequenceUtil.isNotEmpty(subject) && CharSequenceUtil.length(subject) > 300) {
            subject = CharSequenceUtil.sub(subject, 0, 300) + "...";
        }
        return subject;
    }

    /**
     * 乱码解析
     *
     * @param text 乱码字段
     * @return str
     */
    public static String decodeText(String text) {
        if (CharSequenceUtil.isEmpty(text)) {
            return "";
        } else {
            String strRet;
            try {
                text = text.replace("gb2312", "gbk");
                text = text.replace("GB2312", "gbk");
                text = text.replace("hz-gb-2312", "gbk");
                text = text.replace("HZ-GB-2312", "gbk");
                text = text.replace("x-gbk", "gbk");
                // text = text.replace("'", "");
                text = text.replace("\\?=\r\n\t =\\?gbk\\?B\\?", "");
                text = text.replace("\\?=\r\n\t =\\?gbk\\?Q\\?", "");
                text = text.replace("\\?=\r\n =\\?gbk\\?B\\?", "");
                text = text.replace("\\?=\r\n =\\?gbk\\?Q\\?", "");
                text = text.replace("\\?=\r\n\t=\\?gbk\\?B\\?", "");
                text = text.replace("\\?=\r\n\t=\\?gbk\\?Q\\?", "");
                text = text.replace("\\?\\=\\=\\?gbk\\?B\\?", "");
                text = text.replace("\\?\\=\\=\\?gbk\\?Q\\?", "");
                if (!text.toLowerCase().contains("==?=\r\n\t") && !text.toLowerCase().contains("=?=\r\n ")
                        && text.toLowerCase().contains("utf-8")) {
                    text = text.replace("(?i)utf-8", "UTF-8");
                    if (!text.toLowerCase().contains("utf-8?b?") || !text.toLowerCase().contains("utf-8?q?")) {
                        text = text.replace("\\?=\r\n\t =\\?UTF\\-8\\?B\\?", "");
                        text = text.replace("\\?=\r\n\t =\\?UTF\\-8\\?Q\\?", "");
                        text = text.replace("\\?=\r\n =\\?UTF\\-8\\?B\\?", "");
                        text = text.replace("\\?=\r\n =\\?UTF\\-8\\?Q\\?", "");
                        text = text.replace("\\?=\r\n\t=\\?UTF\\-8\\?B\\?", "");
                        text = text.replace("\\?=\r\n\t=\\?UTF\\-8\\?Q\\?", "");
                        text = text.replace("\\?\\=\\=\\?UTF\\-8\\?Q\\?", "");
                        text = text.replace("\\?\\=\\=\\?UTF\\-8\\?B\\?", "");
                    }
                }

                if (text.trim().toLowerCase().contains("=?")) {
                    strRet = MimeUtility.decodeText(text);
                    if (strRet.toLowerCase().contains("=?") && strRet.toLowerCase().contains(" ")) {
                        strRet = strRet.replace(" ", "");
                        strRet = MimeUtility.decodeText(strRet);
                    }
                } else {
                    strRet = new String(text.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
                    boolean isMessyCode = isMessyCode(strRet);
                    if (isMessyCode) {
                        strRet = new String(text.getBytes(StandardCharsets.ISO_8859_1), "GBK");
                        isMessyCode = isMessyCode(strRet);
                    }

                    if (isMessyCode) {
                        strRet = new String(text.getBytes(StandardCharsets.ISO_8859_1), "BIG5");
                        isMessyCode = isMessyCode(strRet);
                    }

                    if (isMessyCode) {
                        strRet = new String(text.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
                    }
                }
            } catch (Exception e) {
                strRet = text;
            }
            strRet = strRet.replace("\ud83c\udf85 ", "");
            return strRet;
        }
    }

    public static boolean isMessyCode(String strName) {
        Matcher m = PATTERN.matcher(strName);
        String after = m.replaceAll("");
        after = after.replace("<", "");
        after = after.replace(">", "");
        after = after.replace("=", "");
        after = after.replace("\\+", "");
        after = after.replace("\\$", "");
        String temp = after.replace("\\p{P}", "");
        char[] ch = temp.trim().toCharArray();
        float chLength = 0.0F;
        float count = 0.0F;

        for (char c : ch) {
            if (!Character.isLetterOrDigit(c)) {
                if (!isChinese(c)) {
                    ++count;
                }
                ++chLength;
            }
        }
        float result = count / chLength;
        return (double) result > 0.4;
    }


}
