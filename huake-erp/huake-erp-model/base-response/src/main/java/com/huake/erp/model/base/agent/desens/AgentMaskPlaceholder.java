package com.huake.erp.model.base.agent.desens;

import java.util.regex.Pattern;

/**
 * 识别“由本系统脱敏产生的占位值被原样回填提交”。
 *
 * <p>判定刻意收敛到结构化掩码形态，避免把正常乘号、规格型号、Markdown 加粗等含 {@code *}
 * 的业务文本误判为占位。自由文本与城市级截断地址不经过本判定。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentMaskPlaceholder {

    /**
     * 邮箱掩码，如 {@code z***@example.com}、{@code ***@example.com}。
     */
    private static final Pattern EMAIL_MASKED =
            Pattern.compile("^[^@\\s]*\\*{2,}[^@\\s]*@[^@\\s]+\\.[A-Za-z]{2,}$");

    /**
     * 电话掩码：仅 {@code ***78} 这类“连续星号 + 末两位”形态。
     *
     * <p>刻意不匹配 {@code **123**}（Markdown 加粗）与 {@code 2*3*4}（规格乘号），避免把正常业务文本
     * 误判为脱敏占位（GGXM-7458 DES-04）。</p>
     */
    private static final Pattern PHONE_MASKED = Pattern.compile("^\\*{2,}\\d{1,4}$");

    /**
     * 国际电话掩码：{@code +49 *** 78}，国家区号必须与末两位同时保留。
     */
    private static final Pattern INTL_PHONE_MASKED =
            Pattern.compile("^\\+\\d{1,3}\\s+\\*{3}\\s+\\d{1,4}$");

    /**
     * 卡号/证件/账号掩码，如 {@code **** 1234}、{@code ************1234}。
     */
    private static final Pattern TAIL_MASKED =
            Pattern.compile("^\\*{4,}\\s?[0-9A-Za-z]{2,4}$");

    /**
     * 纯星号或固定隐藏文案。
     */
    private static final Pattern FIXED_MASKED =
            Pattern.compile("^\\*{3,}$|^已隐藏$|^\\[已隐藏]$");

    private AgentMaskPlaceholder() {
    }

    /**
     * 判断字段值是否为指定类型的脱敏占位。
     *
     * @param value 提交值
     * @param type  字段敏感类型；不可占位检测的类型直接返回 false
     * @return true 表示该值是掩码占位，不能作为真实新值保存
     */
    public static boolean isMasked(String value, AgentSensitiveType type) {
        if (value == null || value.isBlank() || type == null || !type.isPlaceholderDetectable()) {
            return false;
        }
        String trimmed = value.trim();
        switch (type) {
            case EMAIL:
                return EMAIL_MASKED.matcher(trimmed).matches() || FIXED_MASKED.matcher(trimmed).matches();
            case BANK_CARD:
            case BANK_ACCOUNT:
            case ID_CARD:
            case PASSPORT:
            case TAX_NO:
                return TAIL_MASKED.matcher(trimmed).matches() || FIXED_MASKED.matcher(trimmed).matches();
            case ADDRESS:
                // 企业地址按城市级截断输出（如「上海市」），与真实地址无法区分，只拒绝整体隐藏占位
                return FIXED_MASKED.matcher(trimmed).matches();
            case PAYMENT_INFO:
            case BIRTH_DATE:
                return FIXED_MASKED.matcher(trimmed).matches();
            case PHONE:
            case SOCIAL:
                return FIXED_MASKED.matcher(trimmed).matches()
                        || EMAIL_MASKED.matcher(trimmed).matches()
                        || PHONE_MASKED.matcher(trimmed).matches()
                        || INTL_PHONE_MASKED.matcher(trimmed).matches()
                        || TAIL_MASKED.matcher(trimmed).matches();
            case CONTACT_WAYS:
                // GGXM-7458 D-07：聚合串按“方式:值”逐段判断，任一段是掩码即视为回填占位
                return FIXED_MASKED.matcher(trimmed).matches() || hasMaskedSegment(trimmed);
            default:
                return false;
        }
    }

    /**
     * 不依赖字段注解，判断动态字段（如自定义字段 Map）中的字符串是否为强结构化掩码。
     *
     * <p>仅当值符合邮箱、电话、尾号或固定隐藏文案形态时命中，普通文本不会被拦截。</p>
     *
     * @param value 提交值
     * @return true 表示是高置信脱敏占位
     */
    public static boolean isStrongMaskedValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String trimmed = value.trim();
        if (trimmed.indexOf(';') >= 0 || trimmed.indexOf('；') >= 0) {
            return hasMaskedSegment(trimmed);
        }
        return EMAIL_MASKED.matcher(trimmed).matches()
                || TAIL_MASKED.matcher(trimmed).matches()
                || FIXED_MASKED.matcher(trimmed).matches()
                || INTL_PHONE_MASKED.matcher(trimmed).matches()
                || (PHONE_MASKED.matcher(trimmed).matches() && trimmed.replaceAll("[^*]", "").length() >= 2);
    }

    /**
     * 判断“方式:值; 方式:值”聚合串中是否至少一段为掩码占位。
     *
     * @param value 聚合串
     * @return true 表示存在掩码片段
     */
    private static boolean hasMaskedSegment(String value) {
        for (String segment : value.split("[;；\\n]")) {
            String item = segment.trim();
            if (item.isEmpty()) {
                continue;
            }
            int colon = item.indexOf(':');
            int cnColon = item.indexOf('：');
            int index = colon < 0 ? cnColon : (cnColon < 0 ? colon : Math.min(colon, cnColon));
            String segmentValue = index >= 0 && index < item.length() - 1
                    ? item.substring(index + 1).trim() : item;
            if (segmentValue.isEmpty()) {
                continue;
            }
            if (FIXED_MASKED.matcher(segmentValue).matches()
                    || EMAIL_MASKED.matcher(segmentValue).matches()
                    || PHONE_MASKED.matcher(segmentValue).matches()
                    || INTL_PHONE_MASKED.matcher(segmentValue).matches()
                    || TAIL_MASKED.matcher(segmentValue).matches()) {
                return true;
            }
        }
        return false;
    }
}
