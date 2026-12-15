package com.huake.erp.mail.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 邮件正文转纯文本（命令行助手、邮件 AI 共用）
 *
 * @author ai
 * @since 2026-11-16
 */
public final class MailTextUtil {

    /**
     * 正文里引用历史的开始位置（HTML）：本系统写信页的历史/签名分隔注释和签名容器、Gmail / Outlook / 雅虎 / QQ 的引用块
     */
    private static final Pattern HTML_QUOTE = Pattern.compile(
            "<!-- history content -->|<!-- \\d{13} -->|<div[^>]+data-jh-mail-part=\"signature\"|<div[^>]+(?:class=\"[^\"]*(?:gmail_quote|yahoo_quoted)[^\"]*\""
                    + "|id=\"(?:divRplyFwdMsg|appendonsend|isForwardContent|isReplyContent)\")|<blockquote",
            Pattern.CASE_INSENSITIVE);
    /**
     * 纯文本里引用历史的开始行
     */
    private static final Pattern TEXT_QUOTE = Pattern.compile(
            "^(?:-{2,}\\s*(?:Original Message|原始邮件|Forwarded message|转发邮件)\\s*-{2,}.*"
                    + "|On .{4,200}wrote:\\s*|在.{4,200}写道[:：]\\s*"
                    + "|(?:From|发件人|寄件者|Van|De|Von|Da|От)\\s*[:：].*\\n(?:.*\\n){0,3}?\\s*"
                    + "(?:Sent|Date|发送时间|日期|寄件日期|Verzonden|Envoyé|Gesendet|Inviato|Enviado|Отправлено)\\s*[:：].*)$",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE);

    private MailTextUtil() {
    }

    /**
     * HTML 转纯文本：去样式脚本、标签换行、实体还原、合并空行
     *
     * @param html 正文
     * @return 纯文本；入参为空返回空
     */
    public static String toPlainText(String html) {
        if (html == null) {
            return null;
        }
        String text = html.replaceAll("(?is)<(style|script)[^>]*>.*?</\\1>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|tr|li|h\\d)>", "\n")
                .replaceAll("<[^>]+>", "");
        text = text.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&").replace('\u00a0', ' ').replace("\r", "");
        return text.replaceAll("[ \\t]+\n", "\n").replaceAll("\n\\s*\n(\\s*\n)+", "\n\n").trim();
    }

    /**
     * 只保留本封新写的内容：去掉引用的历史邮件、签名，再转纯文本并截断
     *
     * @param html     正文
     * @param maxChars 最多字符数
     * @return 纯文本
     */
    public static String newContent(String html, int maxChars) {
        if (html == null) {
            return "";
        }
        Matcher m = HTML_QUOTE.matcher(html);
        String text = toPlainText(m.find() ? html.substring(0, m.start()) : html);
        Matcher t = TEXT_QUOTE.matcher(text);
        if (t.find()) {
            text = text.substring(0, t.start()).trim();
        }
        return collectWithinLimit(text, maxChars);
    }

    /**
     * 按行过滤引用前缀（&gt;）并在达到字符预算时提前截断，避免对超大邮件全量拼接字符串。
     */
    private static String collectWithinLimit(String text, int maxChars) {
        if (text.isEmpty() || maxChars <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(text.length(), maxChars + 2));
        int start = 0;
        int len = text.length();
        boolean truncated = false;
        while (start <= len) {
            int nl = text.indexOf('\n', start);
            String line = nl < 0 ? text.substring(start) : text.substring(start, nl);
            if (!line.startsWith(">")) {
                if (sb.length() > 0) {
                    if (sb.length() >= maxChars) {
                        truncated = true;
                        break;
                    }
                    sb.append('\n');
                }
                int remaining = maxChars - sb.length();
                if (line.length() > remaining) {
                    sb.append(line, 0, Math.max(0, remaining));
                    truncated = true;
                    break;
                }
                sb.append(line);
            }
            if (nl < 0) {
                break;
            }
            start = nl + 1;
        }
        return truncated ? sb + "…" : sb.toString();
    }
}
