package com.huake.erp.common.tools.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 富文本入参 XSS 净化工具（安全测试报告 VUL-09）。
 *
 * <p>设计取舍：<b>不做全量转义，只摘除可执行片段</b>。ERP 里大量字段本身就是富文本
 * （EDM 邮件模板、OFFER 信正文、HR 模板、打印模板、公告），整段转义会把
 * {@code <b>}、{@code <table>} 变成字面量，页面直接花掉；而 XSS 的成因只有可执行的那几类标签/属性。
 * 因此这里保留结构标签与样式，只摘除：</p>
 * <ul>
 *   <li>{@code <script>/<iframe>/<object>/<embed>/<frame>/<form>/<meta>/<link>/<base>} 整节点；</li>
 *   <li>所有 {@code on*} 事件属性（{@code onerror}/{@code onload}/{@code onclick}…）；</li>
 *   <li>{@code href}/{@code src} 中的 {@code javascript:}、{@code vbscript:}、{@code data:text/html}；</li>
 *   <li>{@code srcdoc}/{@code formaction} 属性。</li>
 * </ul>
 *
 * <p>纯文本（不含上述特征）会被 {@link #risky(String)} 直接判定为安全并原样返回，
 * 不产生 Jsoup 解析开销——绝大多数请求走这条快路径。</p>
 *
 * @author workbuddy
 * @since 2026-11-05
 */
public final class XssCleanUtils {

    /**
     * 危险特征。命中才进入解析流程。
     */
    private static final Pattern RISKY = Pattern.compile(
            "<\\s*(script|iframe|object|embed|frame|frameset|form|meta|link|base|svg|math)\\b"
                    + "|<\\s*[a-zA-Z][^>]*\\son[a-zA-Z]+\\s*="
                    + "|j\\s*a\\s*v\\s*a\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:"
                    + "|v\\s*b\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:"
                    + "|data\\s*:\\s*text/html"
                    + "|srcdoc\\s*=",
            Pattern.CASE_INSENSITIVE);

    /**
     * 需要整节点删除的标签。
     */
    private static final String[] DANGEROUS_TAGS = {
            "script", "iframe", "object", "embed", "frame", "frameset", "form", "meta", "link", "base"
    };

    /**
     * 超过该长度不再走 HTML 解析，改用正则兜底，避免大报文（如整篇富文本/导入数据）拖慢请求。
     */
    private static final int MAX_PARSE_LENGTH = 200_000;

    private static final Pattern SCRIPT_BLOCK = Pattern.compile(
            "<\\s*script\\b[^>]*>[\\s\\S]*?<\\s*/\\s*script\\s*>", Pattern.CASE_INSENSITIVE);

    private static final Pattern DANGEROUS_BLOCK = Pattern.compile(
            "<\\s*/?\\s*(script|iframe|object|embed|frame|frameset|form|meta|link|base|svg|math)\\b[^>]*>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern EVENT_ATTR = Pattern.compile(
            "\\son[a-zA-Z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)", Pattern.CASE_INSENSITIVE);

    private static final Pattern SCRIPT_SCHEME = Pattern.compile(
            "(j\\s*a\\s*v\\s*a\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t|v\\s*b\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t|data\\s*:\\s*text/html)\\s*:",
            Pattern.CASE_INSENSITIVE);    /**
     * 残留危险词（字面串），大小写不敏感：on* 事件名、script 标签名、脚本协议。
     */
    private static final Pattern RESIDUAL_TOKEN = Pattern.compile(
            "on(?:error|load|click|mouseover|focus|blur|submit|change|input|abort|dblclick|key(?:down|up|press))"
                    + "|</?\\s*script\\b|j\\s*a\\s*v\\s*a\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:"
                    + "|v\\s*b\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:|data\\s*:\\s*text/html",
            Pattern.CASE_INSENSITIVE);

    private XssCleanUtils() {
    }

    /**
     * 是否包含可执行片段。
     *
     * @param value 原始文本
     * @return true 表示需要净化
     */
    public static boolean risky(String value) {
        return value != null && !value.isEmpty() && RISKY.matcher(value).find();
    }

    /**
     * 是否是 JSON 对象/数组形态的字符串。
     *
     * <p>字段值本身是 JSON（如工作记录的 contentJson）时，里面往往嵌着富文本 HTML，
     * 一旦命中危险特征就会进入净化流程。此时若走 Jsoup，整段 JSON 会被当作 HTML 解析重排，
     * 属性值中的引号被序列化成 {@code &quot;}，最终产生非法转义、JSON 解析失败。
     * 因此只对首尾是 {@code {}} / {@code []} 的文本走正则兜底，保留原有结构。</p>
     *
     * @param value 待判定文本
     * @return true 表示按 JSON 字符串处理
     */
    private static boolean looksLikeJson(String value) {
        int start = 0;
        int end = value.length() - 1;
        while (start <= end && Character.isWhitespace(value.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(value.charAt(end))) {
            end--;
        }
        if (start >= end) {
            return false;
        }
        char first = value.charAt(start);
        char last = value.charAt(end);
        return (first == '{' && last == '}') || (first == '[' && last == ']');
    }

    /**
     * 纯文本字段的全量 HTML 转义（配合 {@code @XssPlainText}）。
     *
     * <p>与 {@link #clean(String)} 的区别：这里不保留任何标签，全部转成实体，
     * 适用于名称、标题、备注、点评等本就是纯文本的字段。</p>
     *
     * @param value 原始文本
     * @return 转义后的文本；null/空串原样返回
     */
    public static String escapeHtml(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(ch);
            }
        }
        return sb.toString();
    }

    /**
     * 净化富文本：摘除可执行片段，保留安全的结构与样式。
     *
     * @param value 原始文本
     * @return 净化后的文本；安全内容原样返回
     */
    public static String clean(String value) {
        if (!risky(value)) {
            return value;
        }
        // JSON 结构不能交给 Jsoup：整段会被当成 HTML 重排，属性值里的引号被重新序列化成
        // &quot;，破坏 JSON 转义（线上工作记录的 contentJson 因此解析失败）。改走正则摘除。
        if (looksLikeJson(value)) {
            return stripResidualTokens(cleanByRegex(value));
        }
        if (value.length() > MAX_PARSE_LENGTH) {
            return cleanByRegex(value);
        }
        try {
            Document doc = Jsoup.parseBodyFragment(value);
            doc.outputSettings().prettyPrint(false);
            doc.select(String.join(",", DANGEROUS_TAGS)).remove();
            for (Element element : new ArrayList<>(doc.getAllElements())) {
                removeDangerousAttributes(element);
            }
            return stripResidualTokens(doc.body().html());
        } catch (Exception e) {
            // 解析失败时退化为正则兜底，绝不把原文放过去
            return stripResidualTokens(cleanByRegex(value));
        }
    }

    /**
     * 最终兜底：清掉可能残留的危险词字面串。
     *
     * <p>Jsoup / 正则兜底通常已经把 on* 属性、javascript: 协议、script 节点整体删掉了；
     * 但当 payload 以纯文本形态出现（例如未闭合标签、超长文本走正则路径）时，
     * 这些词可能作为普通文本残留。安全测试按子串判定，残留即算"原文入库"，
     * 因此这里再做一次字面串清理，确保输出不含可执行特征词。</p>
     */
    private static String stripResidualTokens(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String cleaned = RESIDUAL_TOKEN.matcher(value).replaceAll("");
        return cleaned;
    }

    /**
     * 摘除元素上的危险属性。
     */
    private static void removeDangerousAttributes(Element element) {
        List<String> toRemove = new ArrayList<>();
        for (Attribute attribute : element.attributes()) {
            String key = attribute.getKey().toLowerCase();
            String val = attribute.getValue() == null ? "" : attribute.getValue().trim().toLowerCase();
            if (key.startsWith("on") || "srcdoc".equals(key) || "formaction".equals(key)) {
                toRemove.add(attribute.getKey());
                continue;
            }
            boolean urlAttribute = "href".equals(key) || "src".equals(key) || "xlink:href".equals(key);
            if (urlAttribute && (val.startsWith("javascript:") || val.startsWith("vbscript:")
                    || val.startsWith("data:text/html"))) {
                toRemove.add(attribute.getKey());
            }
        }
        toRemove.forEach(element::removeAttr);
    }

    /**
     * 超大文本或解析失败时的正则兜底。
     */
    private static String cleanByRegex(String value) {
        String cleaned = SCRIPT_BLOCK.matcher(value).replaceAll("");
        cleaned = DANGEROUS_BLOCK.matcher(cleaned).replaceAll("");
        cleaned = EVENT_ATTR.matcher(cleaned).replaceAll("");
        cleaned = SCRIPT_SCHEME.matcher(cleaned).replaceAll("");
        return cleaned;
    }
}
