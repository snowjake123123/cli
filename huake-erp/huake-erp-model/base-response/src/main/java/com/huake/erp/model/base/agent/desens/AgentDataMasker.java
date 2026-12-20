package com.huake.erp.model.base.agent.desens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Agent/CLI 敏感数据脱敏规则集合。
 *
 * <p>纯函数、无 Spring 依赖，是 CLI 出口的统一“敏感值清洗层”：序列化器、写操作预览、校验问题、
 * 查重提示、邮件正文与附件名均调用本类，避免各处各写一套规则。对应评审稿第 2.1～2.3 节：
 * 手机在无法可靠识别国际区号时仅保留末两位；邮箱保留首字符与域名（本地部分仅一位时不保留首字符）；
 * 金融与证件类仅保留末四位；企业地址最多保留到城市，个人住址整体隐藏；收付款资料、社交账号整体隐藏；
 * 自由文本按高置信规则替换，并在截断前完成脱敏；邮件正文先整段隐藏引用与签名再清洗。</p>
 *
 * <p>注意：本类只负责“出口展示掩码”，不负责写回占位识别，后者见 {@link AgentMaskPlaceholder}。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentDataMasker {

    /**
     * 固定“已隐藏”文案，用于社交账号、收付款资料、个人住址等不适合保留片段的字段。
     */
    public static final String HIDDEN = "已隐藏";

    /**
     * 邮件引用段落被整段隐藏后的占位文案。
     */
    public static final String QUOTE_HIDDEN = "[已隐藏引用]";

    /**
     * 邮件签名段落被整段隐藏后的占位文案。
     */
    public static final String SIGNATURE_HIDDEN = "[已隐藏签名]";

    /**
     * 邮箱整体匹配。
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /**
     * 18 位身份证号：6 位地区码 + 合法出生日期 + 3 位顺序码 + 校验位（末位允许 X）。
     *
     * <p>强制校验出生日期段，避免把 18 位订单号、运单号等纯数字业务编号误判为证件号。</p>
     */
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
            "(?<![0-9A-Za-z])[1-9]\\d{5}(?:19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]"
                    + "(?![0-9A-Za-z])");

    /**
     * 带标签的电话号码，如“电话：+49 176 12345678”“whatsapp:13800001111”。
     */
    private static final Pattern LABELED_PHONE_PATTERN = Pattern.compile(
            "(?i)(电话|手机|联系方式|联系号码|传真|tel(?:ephone)?|phone|mobile|whatsapp|wechat|skype)"
                    + "(\\s*[:：]?\\s*)([+]?[0-9][0-9\\s()\\-]{5,}[0-9])");

    /**
     * 业务编码标签：标签后的数字是业务编码，不得按手机/座机脱敏（GGXM-7458 DES-01）。
     *
     * <p>仅匹配“标签 + 分隔符（空格/冒号/等号/中文冒号）+ 数字”的明确形态，无标签数字不受保护。</p>
     */
    private static final Pattern BUSINESS_CODE_LABEL_PATTERN = Pattern.compile(
            "(?i)(快递单号|运单号|订单号|产品编码|商品编码|物料编码|海关编码|hs编码|sku|货号|批次号)"
                    + "(\\s*[:：=]?\\s*)([0-9][0-9A-Za-z\\-]{3,})");

    /**
     * 无标签的国内手机号（11 位、1[3-9] 开头）；带数字边界避免截取订单号/运单号。
     */
    private static final Pattern MOBILE_PATTERN = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");

    /**
     * 无标签的国际号码，如 {@code +49 176 12345678}；要求以加号开头，避免误伤业务编号。
     */
    private static final Pattern INTL_PHONE_PATTERN =
            Pattern.compile("\\+\\d[\\d\\s()\\-]{6,18}\\d(?!\\d)");

    /**
     * 无标签的国际号码（00 国际前缀形态），如 {@code 0049305550178}。
     */
    private static final Pattern INTL_00_PHONE_PATTERN =
            Pattern.compile("(?<!\\d)00\\d{7,13}(?!\\d)");

    /**
     * 无标签的国内座机，如 {@code 021-88886666}、{@code 0755 12345678}。
     */
    private static final Pattern LANDLINE_PATTERN =
            Pattern.compile("(?<!\\d)0\\d{2,3}[- ]?\\d{7,8}(?!\\d)");

    /**
     * 16~19 位无标签银行卡号（连续数字形态），配合 Luhn 校验或银行语境词使用。
     */
    private static final Pattern CARD_LIKE_PATTERN =
            Pattern.compile("(?<![0-9A-Za-z])[0-9]{16,19}(?![0-9A-Za-z])");

    /**
     * 4-4-4-4 分组形态的银行卡号，如 {@code 6222 0212 3456 7890}。
     */
    private static final Pattern CARD_GROUPED_PATTERN =
            Pattern.compile("(?<![0-9A-Za-z])(?:\\d{4}[ -]){3}\\d{4}(?![0-9A-Za-z])");

    /**
     * 银行语境词：出现后再跟 16~19 位数字时按卡号/账号处理，避免把普通订单号当卡号。
     */
    private static final Pattern CARD_CONTEXT_PATTERN = Pattern.compile(
            "(银行|卡号|账号|帐号|账户|打款|汇款|货款|收款|转账|汇入|汇出|付款|支付)"
                    + "([^0-9\\n]{0,12})([0-9][0-9 -]{14,23}[0-9])");

    /**
     * 已脱敏的电话形态，用于保持重复脱敏幂等。
     */
    private static final Pattern MASKED_PHONE_PATTERN = Pattern.compile("^\\*{2,}\\d{1,4}$");

    /**
     * 已脱敏的国际号码形态，如 {@code +49 *** 78}，用于保持重复脱敏幂等。
     */
    private static final Pattern MASKED_INTL_PHONE_PATTERN =
            Pattern.compile("^\\+\\d{1,3}\\s+\\*{3}\\s+\\d{1,4}$");

    /**
     * 可可靠识别的国家/地区电话区号（E.164）。
     * <p>仅用于决定是否保留 {@code +区号} 前缀，不做 {@code \d{1,3}} 猜测；
     * 不在集合中的号码段一律按未知处理，只保留末两位。</p>
     */
    private static final java.util.Set<String> COUNTRY_CODES = java.util.Set.of(
            "1", "7", "20", "27", "30", "31", "32", "33", "34", "36", "39", "40", "41", "43", "44",
            "45", "46", "47", "48", "49", "51", "52", "53", "54", "55", "56", "57", "58",
            "60", "61", "62", "63", "64", "65", "66", "81", "82", "84", "86",
            "90", "91", "92", "93", "94", "95", "98",
            "211", "212", "213", "216", "218", "220", "221", "222", "223", "224", "225", "226", "227",
            "228", "229", "230", "231", "232", "233", "234", "235", "236", "237", "238", "239",
            "240", "241", "242", "243", "244", "245", "246", "248", "249",
            "250", "251", "252", "253", "254", "255", "256", "257", "258",
            "260", "261", "262", "263", "264", "265", "266", "267", "268", "269",
            "290", "291", "297", "298", "299",
            "350", "351", "352", "353", "354", "355", "356", "357", "358", "359",
            "370", "371", "372", "373", "374", "375", "376", "377", "378", "379",
            "380", "381", "382", "383", "385", "386", "387", "389",
            "420", "421", "423", "500", "501", "502", "503", "504", "505", "506", "507", "508", "509",
            "590", "591", "592", "593", "594", "595", "596", "597", "598", "599",
            "670", "672", "673", "674", "675", "676", "677", "678", "679", "680", "681", "682", "683",
            "685", "686", "687", "688", "689", "690", "691", "692",
            "850", "852", "853", "855", "856", "880", "886",
            "960", "961", "962", "963", "964", "965", "966", "967", "968",
            "970", "971", "972", "973", "974", "975", "976", "977", "979",
            "992", "993", "994", "995", "996", "998");

    /**
     * 已隐藏文案，用于保持重复脱敏幂等。
     */
    private static final Pattern HIDDEN_TEXT_PATTERN = Pattern.compile("^已隐藏$|^\\[已隐藏\\]$");

    /**
     * 邮编标签：邮编本身不具备业务价值，整体隐藏。
     */
    private static final Pattern POSTAL_CODE_LABEL_PATTERN = Pattern.compile(
            "(?i)(邮政编码|邮编|postal\\s*code|postcode|zip(?:\\s*code)?)(\\s*[:：]?\\s*)([0-9A-Za-z][0-9A-Za-z -]{2,9})");

    /**
     * 分机号起始标记。
     */
    private static final Pattern EXTENSION_PATTERN =
            Pattern.compile("(?i)\\s*(?:ext\\.?|extension|x|转|分机)\\s*[0-9]+.*$");

    /**
     * 地址中的市级区划：取地址中第一个“市”级区划片段，兼容“街道在前、城市在后”的写法。
     */
    private static final Pattern CITY_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5]{2,10}市");

    /**
     * 无“市”时可保留的省级区划后缀。
     */
    private static final Pattern PROVINCE_PATTERN =
            Pattern.compile("[\\u4e00-\\u9fa5]{2,12}(?:省|自治区|特别行政区)");

    /**
     * 社交账号标签。WhatsApp 归入电话（保留末两位），不在此列。
     */
    private static final Pattern SOCIAL_LABEL_PATTERN = Pattern.compile(
            "(?i)(微信|wechat|weixin|qq|skype|telegram|linkedin|钉钉|dingtalk|facebook|instagram|twitter)"
                    + "(\\s*[:：]?\\s*)([^\\s,，;；、。]{2,})");

    /**
     * 社交个人主页/联系链接。
     */
    private static final Pattern SOCIAL_LINK_PATTERN = Pattern.compile(
            "(?i)https?://(?:wa\\.me|t\\.me|m\\.me|line\\.me|www\\.linkedin\\.com/in|"
                    + "www\\.facebook\\.com|www\\.instagram\\.com|www\\.twitter\\.com)/[^\\s,，;；、。]*");

    /**
     * 银行账号/卡号标签：保留末四位。
     */
    private static final Pattern BANK_ACCOUNT_LABEL_PATTERN = Pattern.compile(
            "(?i)(银行账号|银行帐号|银行账户|对公账号|对公账户|收款账号|收款帐号|银行卡号|银行卡|卡号|iban|"
                    + "account\\s*(?:no\\.?|number))"
                    + "(\\s*[:：]?\\s*)([A-Za-z0-9][A-Za-z0-9\\s-]{5,})");

    /**
     * 收付款资料标签：开户行、支行、SWIFT/BIC、联行号、收款链接与二维码，整体隐藏。
     */
    private static final Pattern PAYMENT_INFO_LABEL_PATTERN = Pattern.compile(
            "(?i)(开户行|开户银行|开户支行|支行名称|联行号|swift(?:\\s*code)?|bic|收款链接|收款二维码|"
                    + "付款链接|支付链接)"
                    + "(\\s*[:：]?\\s*)([^\\s,，;；、。]{2,})");

    /**
     * 个人住址标签：整体隐藏（评审稿要求个人住址全部隐藏）。
     */
    private static final Pattern PERSONAL_ADDRESS_LABEL_PATTERN = Pattern.compile(
            "(家庭住址|家庭地址|个人住址|住址|居住地址)(\\s*[:：]?\\s*)([^\\n\\r;；。]{2,})");

    /**
     * 企业地址标签：保留到城市，隐藏街道、门牌、楼栋、邮编。
     */
    private static final Pattern BUSINESS_ADDRESS_LABEL_PATTERN = Pattern.compile(
            "(?<!邮箱)(?<!邮件)(?<!网址)(?<!IP)"
                    + "(注册地址|经营地址|办公地址|工厂地址|仓库地址|收货地址|发货地址|开票地址|详细地址|公司地址|地址)"
                    + "(\\s*[:：]?\\s*)([^\\n\\r;；。]{2,})");

    /**
     * 英文地址片段：门牌号 + 街道名 + 街道类型；无法可靠拆分行政区划时整段隐藏。
     */
    private static final Pattern EN_ADDRESS_PATTERN = Pattern.compile(
            "(?i)\\b\\d{1,6}\\s+[A-Za-z0-9.\\- ]{2,40}\\b"
                    + "(?:street|st\\.?|road|rd\\.?|avenue|ave\\.?|lane|ln\\.?|boulevard|blvd\\.?|drive|dr\\.?)\\b"
                    + "[^\\n;。]*");

    /**
     * 邮件引用起始标记：回复历史、转发历史。
     */
    private static final Pattern QUOTE_MARKER_PATTERN = Pattern.compile(
            "(?im)^\\s*>|^-{2,}\\s*(?:原始邮件|原始郵件|Original Message|Forwarded message).*$"
                    + "|^在.{0,80}写道[:：]?\\s*$");

    /**
     * 邮件签名起始标记（仅在正文末尾若干行内生效，避免误伤正文中的“此致”）。
     */
    private static final Pattern SIGNATURE_MARKER_PATTERN = Pattern.compile(
            "^(?:--\\s*|—{2,}|_{5,}|(?:此致|祝好|顺颂商祺|顺祝商祺|商祺|谢谢|"
                    + "Best Regards|Best regards|Kind Regards|Regards|Sincerely|Thanks)[,，!！]?\\s*)$",
            Pattern.CASE_INSENSITIVE);

    /**
     * 签名扫描范围：正文末尾的行数。
     */
    private static final int SIGNATURE_SCAN_LINES = 20;

    /**
     * 官网查询参数中可能携带个人信息的参数名。
     */
    private static final Pattern SENSITIVE_QUERY_KEY_PATTERN = Pattern.compile(
            "(?i).*(?:email|mail|phone|mobile|tel|contact|token|key|secret|password|pwd|"
                    + "session|sid|auth|user|uid|wechat|weixin|qq|openid).*");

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
            case PAYMENT_INFO:
            case BIRTH_DATE:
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
            case MAIL_BODY:
                return maskMailBody(value);
            case DISPLAY_NAME:
                return maskDisplayName(value);
            case FILE_NAME:
                return maskFileName(value);
            case URL:
                return sanitizeUrl(value);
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
        if (local.length() <= 1 || local.matches("\\*+")) {
            // 本地部分仅一位或已是掩码形态时不保留首字符，保证重复脱敏结果稳定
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
        String trimmed = phone.trim();
        if (MASKED_PHONE_PATTERN.matcher(trimmed).matches()
                || MASKED_INTL_PHONE_PATTERN.matcher(trimmed).matches()
                || HIDDEN_TEXT_PATTERN.matcher(trimmed).matches()) {
            // 已脱敏值重复经过本方法时保持原样，避免二次脱敏退化为“已隐藏”（GGXM-7458 D-08）
            return trimmed;
        }
        String main = EXTENSION_PATTERN.matcher(trimmed).replaceAll("");
        String digits = main.replaceAll("\\D", "");
        boolean plusIntl = main.trim().startsWith("+");
        boolean zeroZeroIntl = !plusIntl && digits.startsWith("00");
        if (plusIntl || zeroZeroIntl) {
            String intlDigits = zeroZeroIntl ? digits.substring(2) : digits;
            String countryCode = resolveCountryCode(intlDigits);
            if (countryCode != null) {
                String national = intlDigits.substring(countryCode.length());
                if (national.length() >= 4) {
                    // 保留可可靠识别的国家区号与末两位（+49 *** 78）
                    return "+" + countryCode + " *** " + national.substring(national.length() - 2);
                }
            }
        }
        if (digits.length() < 4) {
            return HIDDEN;
        }
        return "***" + digits.substring(digits.length() - 2);
    }

    /**
     * 从国际号码数字串中识别国家区号（最长匹配，仅认已知区号，不猜测号码段）。
     *
     * @param intlDigits 去掉 {@code +} 或 {@code 00} 后的数字串
     * @return 区号；无法可靠识别返回 null
     */
    private static String resolveCountryCode(String intlDigits) {
        for (int length = 3; length >= 1; length--) {
            if (intlDigits.length() <= length) {
                break;
            }
            String candidate = intlDigits.substring(0, length);
            if (COUNTRY_CODES.contains(candidate)) {
                return candidate;
            }
        }
        return null;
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
     * 已脱敏的展示值原样返回，保证重复脱敏幂等。
     *
     * @param value 展示值
     * @return true 表示已是“已隐藏”或电话掩码形态
     */
    private static boolean isAlreadyMasked(String value) {
        String trimmed = value.trim();
        return MASKED_PHONE_PATTERN.matcher(trimmed).matches() || HIDDEN_TEXT_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Luhn 校验，用于在无标签时区分真实银行卡号与普通长数字（订单号、运单号）。
     *
     * @param digits 纯数字串
     * @return true 表示通过校验
     */
    private static boolean luhnValid(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }

    /**
     * 无标签卡号：仅当通过 Luhn 校验时按卡号掩码，避免误伤订单号/运单号。
     *
     * @param raw 原始数字片段
     * @return 掩码值；不可靠时原样返回
     */
    private static String maskCardIfReliable(String raw) {
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() < 16 || digits.length() > 19 || !luhnValid(digits)) {
            return raw;
        }
        return maskTailDigits(digits, 4);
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
     * <p>GGXM-7458 D-01：按方式类型逐段处理，社交账号（微信、Skype、QQ 等）整体隐藏，
     * 电话类保留末两位，邮箱保留首字符与域名；已脱敏片段原样保留，保证重复脱敏幂等。</p>
     *
     * @param contactWays 原始聚合串
     * @return 逐段掩码后的字符串
     */
    public static String maskContactWays(String contactWays) {
        if (contactWays == null || contactWays.isEmpty()) {
            return contactWays;
        }
        StringBuilder result = new StringBuilder(contactWays.length());
        for (String segment : contactWays.split("[;；\\n]")) {
            String item = segment.trim();
            if (item.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append("; ");
            }
            result.append(maskContactWaySegment(item));
        }
        return result.length() == 0 ? contactWays : result.toString();
    }

    /**
     * 掩码单个“方式:值”片段。
     *
     * @param segment 片段
     * @return 掩码后的片段
     */
    private static String maskContactWaySegment(String segment) {
        int colon = segment.indexOf(':');
        int cnColon = segment.indexOf('：');
        int index = colon < 0 ? cnColon : (cnColon < 0 ? colon : Math.min(colon, cnColon));
        if (index <= 0 || index == segment.length() - 1) {
            // 无“方式:值”结构时按自由文本规则兜底
            return maskText(segment);
        }
        String way = segment.substring(0, index).trim();
        String value = segment.substring(index + 1).trim();
        return way + ":" + maskContactWayValue(way, value);
    }

    /**
     * 按联系方式类型掩码值。
     *
     * @param way   方式键（字段键或中文名称）
     * @param value 原始值
     * @return 掩码值
     */
    private static String maskContactWayValue(String way, String value) {
        if (isAlreadyMasked(value)) {
            return value;
        }
        String key = way.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_');
        if (key.startsWith("CONTACT") && key.length() > 7) {
            // 兼容 contactPhone / contact_wechat 这类字段键写法
            key = key.substring(7);
            if (key.startsWith("_")) {
                key = key.substring(1);
            }
        }
        switch (key) {
            case "PHONE":
            case "MOBILE":
            case "TEL":
            case "TELEPHONE":
            case "FAX":
            case "LANDLINE":
            case "LANDLINE_PHONE":
            case "WORK_PHONE":
            case "WHATSAPP":
            case "电话":
            case "手机":
            case "座机":
            case "传真":
                return maskPhone(value);
            case "EMAIL":
            case "MAIL":
            case "E_MAIL":
            case "EMAIL2":
            case "邮箱":
                return maskEmail(value);
            case "WECHAT":
            case "WEIXIN":
            case "QQ":
            case "SKYPE":
            case "TRADE_MANAGER":
            case "DING_TALK":
            case "DINGTALK":
            case "ALI_THOUSANDS_OF_COWS":
            case "FACEBOOK":
            case "LINKEDIN":
            case "TWITTER":
            case "INSTAGRAM":
            case "PINTEREST":
            case "TIK_TOK":
            case "DOU_YIN":
            case "YOU_TOBE":
            case "TELEGRAM":
            case "LINE":
            case "微信":
            case "钉钉":
            case "抖音":
                // 社交账号无法保留可识别片段，整体隐藏（GGXM-7458 D-01）
                return HIDDEN;
            default:
                return maskText(value);
        }
    }

    /**
     * 自由文本脱敏：替换其中高置信的邮箱、证件号、电话、社交账号、收付款资料与地址片段。
     *
     * <p>不处理无标签、非手机形态的长数字，避免误伤运单号、订单号、规格型号与金额。银行指令、
     * 地址段落与签名无法可靠分离时整段隐藏；本方法不处理邮件引用/签名，邮件正文请用
     * {@link #maskMailBody(String)}。</p>
     *
     * @param text 原始文本
     * @return 替换敏感片段后的文本
     */
    public static String maskText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = text;
        // 业务编码（运单号/订单号/产品编码等）先按标签暂存，避免编码中的数字段被手机/座机规则误伤
        List<String> protectedCodes = new ArrayList<>();
        result = protectBusinessCodes(result, protectedCodes);
        result = replaceAll(result, EMAIL_PATTERN, AgentDataMasker::maskEmail);
        result = replaceAll(result, ID_CARD_PATTERN, value -> maskTailChars(value, 4));
        result = replaceAll(result, SOCIAL_LINK_PATTERN, value -> HIDDEN);
        result = replaceLabeled(result, LABELED_PHONE_PATTERN, AgentDataMasker::maskPhone, 3);
        result = replaceLabeled(result, BANK_ACCOUNT_LABEL_PATTERN,
                value -> maskTailDigits(value, 4), 3);
        // GGXM-7458 D-02：无标签卡号在银行语境词后直接按卡号处理，独立长数字需通过 Luhn 校验
        result = replaceLabeled(result, CARD_CONTEXT_PATTERN,
                value -> maskTailDigits(value, 4), 3);
        result = replaceAll(result, CARD_LIKE_PATTERN, AgentDataMasker::maskCardIfReliable);
        result = replaceAll(result, CARD_GROUPED_PATTERN, AgentDataMasker::maskCardIfReliable);
        result = replaceLabeled(result, PAYMENT_INFO_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceLabeled(result, PERSONAL_ADDRESS_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceLabeled(result, BUSINESS_ADDRESS_LABEL_PATTERN,
                AgentDataMasker::maskAddress, 3);
        result = replaceAll(result, EN_ADDRESS_PATTERN, value -> HIDDEN);
        result = replaceLabeled(result, POSTAL_CODE_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceLabeled(result, SOCIAL_LABEL_PATTERN, value -> HIDDEN, 3);
        // 国际号码优先于国内规则：+49... 与 00 49... 都保留可识别的国家区号
        result = replaceAll(result, INTL_00_PHONE_PATTERN, AgentDataMasker::maskPhone);
        result = replaceAll(result, INTL_PHONE_PATTERN, AgentDataMasker::maskPhone);
        result = replaceAll(result, MOBILE_PATTERN, AgentDataMasker::maskPhone);
        result = replaceAll(result, LANDLINE_PATTERN, AgentDataMasker::maskPhone);
        return restoreBusinessCodes(result, protectedCodes);
    }

    /**
     * 暂存“业务标签 + 分隔符 + 数字”中的数字，替换为内部占位符。
     *
     * @param source          源文本
     * @param protectedValues 暂存值容器，按占位符序号追加
     * @return 已用占位符替换业务编码的文本
     */
    private static String protectBusinessCodes(String source, List<String> protectedValues) {
        Matcher matcher = BUSINESS_CODE_LABEL_PATTERN.matcher(source);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            protectedValues.add(matcher.group(3));
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(
                    matcher.group(1) + matcher.group(2) + businessCodeToken(protectedValues.size() - 1)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 还原被暂存的业务编码。
     *
     * @param source          脱敏后的文本
     * @param protectedValues 暂存值容器
     * @return 还原业务编码后的文本
     */
    private static String restoreBusinessCodes(String source, List<String> protectedValues) {
        String restored = source;
        for (int index = 0; index < protectedValues.size(); index++) {
            restored = restored.replace(businessCodeToken(index), protectedValues.get(index));
        }
        return restored;
    }

    /**
     * 业务编码占位符：控制字符包裹的序号，不会命中任何号码/卡号规则。
     *
     * @param index 占位符序号
     * @return 占位符文本
     */
    private static String businessCodeToken(int index) {
        return "\u0001" + index + "\u0001";
    }

    /**
     * 邮件正文脱敏：先整段识别引用与签名并隐藏，再对剩余正文执行自由文本规则。
     *
     * <p>引用与签名无法可靠逐行分离，按评审稿“无法可靠分离时整段隐藏”。截断必须在本方法之后执行，
     * 避免截断把联系方式切成无法识别的片段。</p>
     *
     * @param body 正文纯文本
     * @return 脱敏后的正文
     */
    public static String maskMailBody(String body) {
        if (body == null || body.isEmpty()) {
            return body;
        }
        int quoteIndex = indexOfQuoteStart(body);
        String main = quoteIndex >= 0 ? body.substring(0, quoteIndex) : body;
        int signatureIndex = indexOfSignatureStart(main);
        String content = signatureIndex >= 0 ? main.substring(0, signatureIndex) : main;

        StringBuilder masked = new StringBuilder(maskText(content));
        if (signatureIndex >= 0) {
            masked.append('\n').append(SIGNATURE_HIDDEN);
        }
        if (quoteIndex >= 0) {
            masked.append('\n').append(QUOTE_HIDDEN);
        }
        return masked.toString();
    }

    /**
     * 先脱敏再截断邮件正文（评审稿 2.3：自由文本不得先截断后脱敏）。
     *
     * @param body  正文纯文本
     * @param limit 最大字符数；小于等于 0 表示不截断
     * @return 已脱敏并按需截断的正文
     */
    public static String maskAndTruncateMailBody(String body, int limit) {
        String masked = maskMailBody(body);
        if (masked == null || limit <= 0 || masked.length() <= limit) {
            return masked;
        }
        return masked.substring(0, limit);
    }

    /**
     * 显示名脱敏：保留名称文字，脱敏混入的邮箱、证件号、手机号与长数字串。
     *
     * @param name 显示名
     * @return 脱敏后的显示名
     */
    public static String maskDisplayName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        String result = maskText(name);
        // 显示名中出现 7 位以上连续数字时按电话处理，名称本身不应包含业务编号
        return replaceAll(result, Pattern.compile("(?<!\\d)\\d{7,}(?!\\d)"), AgentDataMasker::maskPhone);
    }

    /**
     * 附件文件名脱敏：保留文件名主体，脱敏混入的邮箱、身份证号与手机号。
     *
     * <p>不使用“任意长数字”规则，避免把日期、版本号、单号类文件名误判为电话。</p>
     *
     * @param fileName 文件名
     * @return 脱敏后的文件名
     */
    public static String maskFileName(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return fileName;
        }
        String result = replaceAll(fileName, EMAIL_PATTERN, AgentDataMasker::maskEmail);
        result = replaceAll(result, ID_CARD_PATTERN, value -> maskTailChars(value, 4));
        result = replaceAll(result, MOBILE_PATTERN, AgentDataMasker::maskPhone);
        return replaceAll(result, INTL_PHONE_PATTERN, AgentDataMasker::maskPhone);
    }

    /**
     * 官网地址清洗：保留协议、域名与路径，去除可能携带个人信息的查询参数与用户信息。
     *
     * @param url 原始网址（可能以分号分隔多个）
     * @return 清洗后的网址
     */
    public static String sanitizeUrl(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        String[] parts = url.split("[;；]");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append(';');
            }
            result.append(sanitizeSingleUrl(trimmed));
        }
        return result.toString();
    }

    /**
     * 清洗单个网址。
     *
     * @param url 网址
     * @return 清洗后的网址
     */
    private static String sanitizeSingleUrl(String url) {
        int query = url.indexOf('?');
        int fragment = url.indexOf('#');
        int cut = query < 0 ? fragment : (fragment < 0 ? query : Math.min(query, fragment));
        String base = cut < 0 ? url : url.substring(0, cut);
        // 去除 user:password@host 中的用户信息
        int scheme = base.indexOf("://");
        if (scheme > 0) {
            int at = base.indexOf('@', scheme + 3);
            int slash = base.indexOf('/', scheme + 3);
            if (at > 0 && (slash < 0 || at < slash)) {
                base = base.substring(0, scheme + 3) + base.substring(at + 1);
            }
        }
        if (query < 0) {
            return maskText(base);
        }
        int end = url.indexOf('#', query);
        String queryString = end < 0 ? url.substring(query + 1) : url.substring(query + 1, end);
        StringBuilder kept = new StringBuilder();
        for (String pair : queryString.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            if (SENSITIVE_QUERY_KEY_PATTERN.matcher(key).matches()
                    || EMAIL_PATTERN.matcher(value).find()
                    || MOBILE_PATTERN.matcher(value).find()) {
                continue;
            }
            if (kept.length() > 0) {
                kept.append('&');
            }
            kept.append(pair);
        }
        String maskedBase = maskText(base);
        return kept.length() == 0 ? maskedBase : maskedBase + "?" + kept;
    }

    /**
     * 查找邮件引用段落的起始位置。
     *
     * @param body 正文
     * @return 起始下标；无引用返回 -1
     */
    private static int indexOfQuoteStart(String body) {
        Matcher matcher = QUOTE_MARKER_PATTERN.matcher(body);
        if (!matcher.find()) {
            return -1;
        }
        int index = matcher.start();
        if (index == 0) {
            // 整封邮件都是引用内容，整段隐藏
            return 0;
        }
        // 虚线分隔的“原始邮件/转发邮件”是可靠引用标记；其余标记需位于正文后段才整段隐藏，
        // 避免把正文前部的普通句子误判为引用。
        boolean dashedSeparator = body.charAt(index) == '-';
        String before = body.substring(0, index);
        return dashedSeparator || index > body.length() / 3 || before.contains("-----") ? index : -1;
    }

    /**
     * 在正文末尾若干行内查找签名起始位置。
     *
     * @param main 去掉引用后的正文
     * @return 起始下标；无签名返回 -1
     */
    private static int indexOfSignatureStart(String main) {
        if (main == null || main.isEmpty()) {
            return -1;
        }
        int lineStart = main.length();
        int scanned = 0;
        while (lineStart > 0 && scanned <= SIGNATURE_SCAN_LINES) {
            int previousBreak = main.lastIndexOf('\n', lineStart - 1);
            int start = previousBreak + 1;
            String line = main.substring(start, lineStart).trim();
            if (!line.isEmpty() && SIGNATURE_MARKER_PATTERN.matcher(line).matches()) {
                // 签名标记前至少还有一行正文，避免整封邮件仅一句问候时被全部隐藏
                return start > 0 ? start : -1;
            }
            if (!line.isEmpty()) {
                scanned++;
            }
            lineStart = previousBreak < 0 ? 0 : previousBreak;
        }
        return -1;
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

    /**
     * 替换“标签 + 分隔符 + 值”结构中的值部分，保留标签便于阅读。
     *
     * @param source     源字符串
     * @param pattern    三组结构：标签、分隔符、值
     * @param replacer   值转换函数
     * @param valueGroup 值所在分组序号
     * @return 替换后的字符串
     */
    private static String replaceLabeled(String source, Pattern pattern,
                                         Function<String, String> replacer, int valueGroup) {
        Matcher matcher = pattern.matcher(source);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            String value = matcher.group(valueGroup);
            String replacement = matcher.group(1) + matcher.group(2) + replacer.apply(value);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
