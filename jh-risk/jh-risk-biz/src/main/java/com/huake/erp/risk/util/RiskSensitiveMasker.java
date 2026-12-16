package com.huake.erp.risk.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 风控事件/审计/通知链路的敏感值清洗（GGXM-7458 D-13）。
 *
 * <p>风险事件写入 {@code risk_event.user_name} 前，以及通知接收人快照写入
 * {@code notify_receivers} 前，统一按与 CLI 脱敏一致的规则清洗：
 * 手机号保留末两位、座机保留末两位、邮箱保留首字符与域名、证件号保留末四位。
 * 已脱敏值与纯数字（用户 ID）保持原样，保证重复清洗与通知路由幂等。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
public final class RiskSensitiveMasker {

    /**
     * 通用脱敏文案。
     */
    public static final String HIDDEN = "已隐藏";

    /**
     * 邮箱：保留首字符与域名。
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");

    /**
     * 18 位身份证号：保留末四位。
     */
    private static final Pattern ID_CARD_PATTERN =
            Pattern.compile("(?<![0-9A-Za-z])\\d{17}[0-9Xx](?![0-9A-Za-z])");

    /**
     * 手机号：保留末两位。
     */
    private static final Pattern MOBILE_PATTERN =
            Pattern.compile("(?<![0-9A-Za-z])1[3-9]\\d{9}(?![0-9A-Za-z])");

    /**
     * 座机号（区号-号码）：保留末两位。
     */
    private static final Pattern LANDLINE_PATTERN =
            Pattern.compile("(?<!\\d)0\\d{2,3}[- ]?\\d{7,8}(?!\\d)");

    /**
     * 已脱敏的电话形态。
     */
    private static final Pattern MASKED_PHONE_PATTERN = Pattern.compile("^\\*{2,}\\d{1,4}$");

    /**
     * 通知接收人分隔符。
     */
    private static final String RECEIVER_SEPARATOR = ",";

    private RiskSensitiveMasker() {
    }

    /**
     * 自由文本清洗：手机号、座机、邮箱、证件号。
     *
     * @param value 原始文本
     * @return 清洗后的文本；null 原样返回
     */
    public static String maskText(String value) {
        if (Objects.isNull(value) || value.isEmpty()) {
            return value;
        }
        String result = replaceAll(value, EMAIL_PATTERN, RiskSensitiveMasker::maskEmail);
        result = replaceAll(result, ID_CARD_PATTERN, match -> "**** " + lastDigits(match, 4));
        result = replaceAll(result, MOBILE_PATTERN, RiskSensitiveMasker::maskPhone);
        result = replaceAll(result, LANDLINE_PATTERN, RiskSensitiveMasker::maskPhone);
        return result;
    }

    /**
     * 手机号脱敏：保留末两位；已脱敏值原样返回。
     *
     * @param phone 原始号码
     * @return 脱敏结果
     */
    public static String maskPhone(String phone) {
        if (Objects.isNull(phone) || phone.isEmpty()) {
            return phone;
        }
        String trimmed = phone.trim();
        if (MASKED_PHONE_PATTERN.matcher(trimmed).matches() || HIDDEN.equals(trimmed)) {
            return trimmed;
        }
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return HIDDEN;
        }
        return "***" + digits.substring(digits.length() - 2);
    }

    /**
     * 邮箱脱敏：保留首字符与域名；已脱敏值原样返回。
     *
     * @param email 原始邮箱
     * @return 脱敏结果
     */
    public static String maskEmail(String email) {
        if (Objects.isNull(email) || email.isEmpty()) {
            return email;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return email;
        }
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.contains("***")) {
            return email;
        }
        boolean single = local.length() < 2;
        return (single ? "" : local.substring(0, 1)) + "***" + domain;
    }

    /**
     * 通知接收人快照清洗：纯数字用户 ID 保持原样，其余内容按自由文本规则清洗。
     *
     * @param receivers 逗号分隔的接收人
     * @return 清洗后的接收人串
     */
    public static String maskReceiverIds(String receivers) {
        if (Objects.isNull(receivers) || receivers.isEmpty()) {
            return receivers;
        }
        List<String> masked = new ArrayList<>();
        for (String token : receivers.split(RECEIVER_SEPARATOR)) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            masked.add(trimmed.matches("\\d+") ? trimmed : maskText(trimmed));
        }
        return String.join(RECEIVER_SEPARATOR, masked);
    }

    /**
     * 正则替换，保留分组外的上下文。
     *
     * @param value       原始文本
     * @param pattern     匹配规则
     * @param replacement 替换函数
     * @return 替换后的文本
     */
    private static String replaceAll(String value, Pattern pattern,
                                     java.util.function.Function<String, String> replacement) {
        Matcher matcher = pattern.matcher(value);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.apply(matcher.group())));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 取字符串末尾的数字。
     *
     * @param value 原始值
     * @param tail  保留位数
     * @return 末位数字
     */
    private static String lastDigits(String value, int tail) {
        String digits = value.replaceAll("[^0-9Xx]", "");
        return digits.length() <= tail ? digits : digits.substring(digits.length() - tail);
    }
}
