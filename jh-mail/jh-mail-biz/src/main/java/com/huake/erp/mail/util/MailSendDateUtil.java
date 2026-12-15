package com.huake.erp.mail.util;

import cn.hutool.core.date.DateException;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import lombok.extern.slf4j.Slf4j;

import javax.mail.MessagingException;
import javax.mail.internet.HeaderTokenizer;
import javax.mail.internet.MailDateFormat;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.ParseException;
import java.text.ParsePosition;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Date;

/**
 * 邮件发送时间获取工具类
 *
 * @author xiaokang
 * @since 2024-01-24
 */
@Slf4j
public final class MailSendDateUtil {

    /**
     * 获取发送日期
     *
     * @param msg 邮件信息
     * @return #{@since}
     */
    public static Date getSentDate(MimeMessage msg) throws MessagingException {
        Date sentDate = msg.getSentDate();
        if (sentDate == null) {
            sentDate = getSentDateFromHeaderDate(msg);
        }
        if (sentDate == null) {
            sentDate = getSentDateFromHeaderReceived(msg);
        }
        if (sentDate == null) {
            sentDate = MailParsingUtil.getReceivedDate(msg);
        }
        if (sentDate == null) {
            sentDate = new Date();
        }
        return sentDate;
    }


    private static Date getSentDateFromHeaderDate(MimeMessage mimeMessage) {
        Date date = null;
        try {
            if (mimeMessage.getHeader("Date") == null) {
                return null;
            }

            String dateStr = mimeMessage.getHeader("Date")[0];
            dateStr = MailParsingUtil.decodeText(dateStr);
            if (dateStr.contains("月")) {
                String[] monthsChar = new String[]{"一月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "十一月", "十二月"};
                String[] monthsNum = new String[]{"1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"};

                for (int i = 0; i < monthsChar.length; ++i) {
                    if (dateStr.contains(monthsChar[i])) {
                        dateStr = dateStr.replace(monthsChar[i], monthsNum[i]);
                    }
                }
                DateTimeFormatterBuilder builder = new DateTimeFormatterBuilder();
                DateTimeFormatter specialDateTimeFormatter1 = builder.appendValue(ChronoField.DAY_OF_MONTH)
                        .appendLiteral(" ").appendValue(ChronoField.MONTH_OF_YEAR)
                        .appendLiteral("月 ").appendValue(ChronoField.YEAR)
                        .appendLiteral(" ").appendValue(ChronoField.HOUR_OF_DAY)
                        .appendLiteral(":").appendValue(ChronoField.MINUTE_OF_HOUR)
                        .appendLiteral(":").appendValue(ChronoField.SECOND_OF_MINUTE).appendLiteral(" +/-TZ").toFormatter();

                LocalDateTime localDateTime = LocalDateTime.parse(dateStr, specialDateTimeFormatter1);
                date = Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return date;
    }


    /**
     * 从新到旧选择首个可解析的投递跃点，作为发送时间的近似值。
     */
    private static Date getSentDateFromHeaderReceived(MimeMessage mimeMessage) {
        try {
            String[] receivedHeaders = mimeMessage.getHeader("Received");
            if (receivedHeaders == null) {
                return null;
            }

            MailDateFormat mailDateFormat = new MailDateFormat();
            for (String received : receivedHeaders) {
                if (CharSequenceUtil.isBlank(received)) {
                    continue;
                }
                try {
                    String timePart = getReceivedTimePart(received);
                    if (CharSequenceUtil.isBlank(timePart)) {
                        continue;
                    }
                    // 优先按邮件日期语法解析时区，通用解析兼容历史非标准格式。
                    Date date = mailDateFormat.parse(timePart, new ParsePosition(0));
                    if (date == null) {
                        date = DateUtil.parse(timePart.trim());
                    }
                    if (date != null) {
                        return date;
                    }
                } catch (ParseException | DateException e) {
                    log.debug("跳过无法解析的 Received 跃点", e);
                }
            }
        } catch (MessagingException e) {
            log.warn("读取 Received 头失败", e);
        }
        return null;
    }

    /**
     * 取 RFC 5322 的结构分号之后的日期，忽略引号和注释内的分号。
     * https://www.rfc-editor.org/rfc/rfc5322.html#section-3.6.7
     */
    private static String getReceivedTimePart(String received) throws ParseException {
        HeaderTokenizer tokenizer = new HeaderTokenizer(received, HeaderTokenizer.RFC822);
        int tokenType;
        while ((tokenType = tokenizer.next().getType()) != HeaderTokenizer.Token.EOF) {
            if (tokenType == ';') {
                return tokenizer.getRemainder();
            }
        }
        return null;
    }

    private MailSendDateUtil() {
    }
}
