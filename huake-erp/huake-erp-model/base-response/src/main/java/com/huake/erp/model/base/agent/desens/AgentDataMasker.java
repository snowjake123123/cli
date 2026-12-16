package com.huake.erp.model.base.agent.desens;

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
     * 无标签的国内手机号（11 位、1[3-9] 开头）；带数字边界避免截取订单号/运单号。
     */
    private static final Pattern MOBILE_PATTERN = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");

    /**
     * 无标签的国际号码，如 {@code +49 176 12345678}；要求以加号开头，避免误伤业务编号。
     */
    private static final Pattern INTL_PHONE_PATTERN =
            Pattern.compile("\\+\\d[\\d\\s()\\-]{6,18}\\d(?!\\d)");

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
                    + "[^\\n,;。]*");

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
        result = replaceAll(result, EMAIL_PATTERN, AgentDataMasker::maskEmail);
        result = replaceAll(result, ID_CARD_PATTERN, value -> maskTailChars(value, 4));
        result = replaceAll(result, SOCIAL_LINK_PATTERN, value -> HIDDEN);
        result = replaceLabeled(result, LABELED_PHONE_PATTERN, AgentDataMasker::maskPhone, 3);
        result = replaceLabeled(result, BANK_ACCOUNT_LABEL_PATTERN,
                value -> maskTailDigits(value, 4), 3);
        result = replaceLabeled(result, PAYMENT_INFO_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceLabeled(result, PERSONAL_ADDRESS_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceLabeled(result, BUSINESS_ADDRESS_LABEL_PATTERN,
                AgentDataMasker::maskAddress, 3);
        result = replaceAll(result, EN_ADDRESS_PATTERN, value -> HIDDEN);
        result = replaceLabeled(result, SOCIAL_LABEL_PATTERN, value -> HIDDEN, 3);
        result = replaceAll(result, MOBILE_PATTERN, AgentDataMasker::maskPhone);
        result = replaceAll(result, INTL_PHONE_PATTERN, AgentDataMasker::maskPhone);
        return result;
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
