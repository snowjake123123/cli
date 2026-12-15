package com.huake.erp.model.base.agent.desens;

import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Agent/CLI 敏感数据脱敏规则集合。
 *
 * <p>纯函数、无 Spring 依赖，便于在序列化与文本处理处复用。规则对应评审稿第 2.1 节：
 * 手机在无法可靠识别国际区号时仅保留末两位；邮箱保留首字符与域名（本地部分仅一位时不保留首字符）；
 * 金融与证件类仅保留末四位；企业地址最多保留到城市；自由文本仅高置信替换，避免误伤订单号、规格与运单号。</p>
 *
 * <p>注意：本类只负责“出口展示掩码”，不负责写回占位识别，后者见 {@link AgentMaskPlaceholder}。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentDataMasker {

    /**
     * 固定“已隐藏”文案，用于社交账号、无法解析的地址等不适合保留片段的字段。
     */
    public static final String HIDDEN = "已隐藏";

    /**
     * 邮箱整体匹配。
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /**
     * 18 位身份证号（末位允许 X），使用数字边界避免从更长订单号中截取。
     */
    private static final Pattern ID_CARD_PATTERN =
            Pattern.compile("(?<![0-9A-Za-z])\\d{17}[0-9Xx](?![0-9A-Za-z])");

    /**
     * 带标签的电话号码，如“电话：+49 176 12345678”“whatsapp:13800001111”。
     */
    private static final Pattern LABELED_PHONE_PATTERN = Pattern.compile(
            "(?i)(电话|手机|联系方式|联系号码|传真|tel(?:ephone)?|phone|mobile|whatsapp|wechat|skype)"
                    + "(\\s*[:：]?\\s*)([+]?[0-9][0-9\\s()\\-]{5,}[0-9])");

    /**
     * 联系方式串中的号码片段（字段语义本身即联系方式，可较积极匹配）。
     */
    private static final Pattern CONTACT_NUMBER_PATTERN =
            Pattern.compile("[+]?[0-9][0-9\\s()\\-]{5,}[0-9]");

    /**
     * 分机号起始标记。
     */
    private static final Pattern EXTENSION_PATTERN =
            Pattern.compile("(?i)\\s*(?:ext\\.?|extension|x|转|分机)\\s*[0-9]+.*$");

    /**
     * 地址中的省级/市级区划后缀。
     */
    private static final Pattern CITY_PATTERN = Pattern.compile("^.*?市");

    /**
     * 无“市”时可保留的省级区划后缀。
     */
    private static final Pattern PROVINCE_PATTERN =
            Pattern.compile("^.*?(?:省|自治区|特别行政区|州|盟)");

    private AgentDataMasker() {
    }

    /**
     * 按敏感类型掩码单个字段值。
     *
     * @param value 原始值，允许为 null
     * @param type  敏感类型；为 null 时原样返回
     * @return 掩码后的字符串；凭据类型返回 null（查询出口不返回），入参为空时原样返回空值
     */
    public static String mask(String value, AgentSensitiveType type) {
        if (value == null || value.isEmpty() || type == null) {
            return value;
        }
        switch (type) {
            case EMAIL:
                return maskEmail(value.trim());
            case PHONE:
                return maskPhone(value.trim());
            case SOCIAL:
                return HIDDEN;
            case BANK_CARD:
            case BANK_ACCOUNT:
                return maskTailDigits(value.trim(), 4);
            case ID_CARD:
            case PASSPORT:
            case TAX_NO:
                return maskTailChars(value.trim(), 4);
            case ADDRESS:
                return maskAddress(value.trim());
            case CREDENTIAL:
                return null;
            case CONTACT_WAYS:
                return maskContactWays(value);
            case TEXT:
                return maskText(value);
            default:
                return value;
        }
    }

    /**
     * 掩码邮箱：保留本地部分首字符与完整域名；本地部分仅一位时不保留该字符。
     *
     * @param email 原始邮箱
     * @return 形如 {@code z***@example.com} 或 {@code ***@example.com}
     */
    public static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            // 不是合法邮箱结构，按凭据类保守隐藏，避免原样外泄。
            return HIDDEN;
        }
        String domain = email.substring(at);
        String local = email.substring(0, at);
        if (local.length() <= 1) {
            return "***" + domain;
        }
        return local.charAt(0) + "***" + domain;
    }

    /**
     * 掩码电话号码：去除分机与分隔符后仅保留末两位；无法可靠识别国际区号时不臆造区号。
     *
     * @param phone 原始电话串
     * @return 形如 {@code ***78}；号码过短时整体隐藏
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            return phone;
        }
        String main = EXTENSION_PATTERN.matcher(phone).replaceAll("");
        String digits = main.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return HIDDEN;
        }
        return "***" + digits.substring(digits.length() - 2);
    }

    /**
     * 仅保留数字末若干位，前缀以星号代替。
     *
     * @param value 原始号码
     * @param tail  保留位数
     * @return 形如 {@code **** 1234}；有效数字不足时整体隐藏
     */
    public static String maskTailDigits(String value, int tail) {
        String digits = value.replaceAll("\\D", "");
        if (digits.length() <= tail) {
            return "****";
        }
        return "**** " + digits.substring(digits.length() - tail);
    }

    /**
     * 仅保留字母数字类标识的末若干字符（证件号、统一社会信用代码可能含字母），前缀以星号代替。
     *
     * @param value 原始标识
     * @param tail  保留位数
     * @return 形如 {@code **** X01X}；去除空白后长度不足时整体隐藏
     */
    public static String maskTailChars(String value, int tail) {
        String compact = value.replaceAll("\\s", "");
        if (compact.length() <= tail) {
            return "****";
        }
        return "**** " + compact.substring(compact.length() - tail);
    }

    /**
     * 地址掩码：尽量保留到地级市，无法识别行政区划时整体隐藏。
     *
     * <p>企业地址允许保留国家/省/市，街道、门牌、楼宇等详细部分移除；个人住址因字段层面无法与
     * 企业地址区分，统一按“不能定位到城市即隐藏”的保守策略处理。</p>
     *
     * @param address 原始地址
     * @return 城市级前缀或固定隐藏文案
     */
    public static String maskAddress(String address) {
        Matcher city = CITY_PATTERN.matcher(address);
        if (city.find()) {
            return city.group();
        }
        Matcher province = PROVINCE_PATTERN.matcher(address);
        if (province.find()) {
            return province.group();
        }
        return HIDDEN;
    }

    /**
     * 掩码“类型:号码”拼接的联系方式聚合串，保留类型前缀与分隔结构。
     *
     * @param contactWays 原始聚合串
     * @return 逐段掩码后的字符串
     */
    public static String maskContactWays(String contactWays) {
        String result = EMAIL_PATTERN.matcher(contactWays).replaceAll(match ->
                Matcher.quoteReplacement(maskEmail(match.group())));
        Matcher numberMatcher = CONTACT_NUMBER_PATTERN.matcher(result);
        StringBuilder buffer = new StringBuilder();
        while (numberMatcher.find()) {
            String replacement = Matcher.quoteReplacement(maskPhone(numberMatcher.group()));
            numberMatcher.appendReplacement(buffer, replacement);
        }
        numberMatcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 自由文本脱敏：替换其中高置信的邮箱、身份证号与带标签电话号码。
     *
     * <p>不处理无标签的长数字，避免误伤运单号、订单号、规格型号与金额；无法可靠分离的银行指令、
     * 地址段落与邮件签名，应由调用方按场景整段隐藏或截断，本方法不做激进猜测。</p>
     *
     * @param text 原始文本
     * @return 替换敏感片段后的文本
     */
    public static String maskText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = text;
        result = replaceAll(result, EMAIL_PATTERN, AgentDataMasker::maskEmail);
        result = replaceAll(result, ID_CARD_PATTERN, value -> maskTailChars(value, 4));
        Matcher phoneMatcher = LABELED_PHONE_PATTERN.matcher(result);
        StringBuilder buffer = new StringBuilder();
        while (phoneMatcher.find()) {
            String maskedPhone = maskPhone(phoneMatcher.group(3));
            phoneMatcher.appendReplacement(buffer,
                    Matcher.quoteReplacement(phoneMatcher.group(1) + phoneMatcher.group(2) + maskedPhone));
        }
        phoneMatcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 使用指定替换函数处理所有正则命中。
     *
     * @param source  源字符串
     * @param pattern 匹配模式
     * @param replacer 命中片段转换函数
     * @return 替换后的字符串
     */
    private static String replaceAll(String source, Pattern pattern,
                                     Function<String, String> replacer) {
        Matcher matcher = pattern.matcher(source);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacer.apply(matcher.group())));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
