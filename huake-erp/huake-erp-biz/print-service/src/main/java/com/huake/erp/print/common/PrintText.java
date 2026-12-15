package com.huake.erp.print.common;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.http.HtmlUtil;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 打印数据里的文字整理：英文版取值、富文本转纯文本
 *
 * @author kian
 * @since 2026-11-03
 */
public final class PrintText {

    private static final Pattern TAG = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9]*)[^>]*>");

    private PrintText() {
    }

    /**
     * 有英文版的字段（{@link com.huake.erp.print.schema.PrintField#en()}）的英文值：英文没填时用中文
     *
     * @param cn      中文
     * @param english 英文
     * @return 英文，没填时中文
     */
    public static String en(String cn, String english) {
        return CharSequenceUtil.isNotBlank(english) ? english : cn;
    }

    /**
     * 富文本（条款编辑器保存的 HTML）→ 纯文本：段落、标题、换行各占一行，有序列表编号「1. 」，无序列表「• 」；
     * 不是 HTML 的原样返回
     *
     * @param html 富文本
     * @return 纯文本
     */
    public static String plain(String html) {
        if (CharSequenceUtil.isBlank(html) || !TAG.matcher(html).find()) {
            return html;
        }
        StringBuilder out = new StringBuilder();
        // 每一层列表：有序时记到第几项，无序为 -1
        Deque<int[]> lists = new ArrayDeque<>();
        Matcher m = TAG.matcher(html);
        int last = 0;
        while (m.find()) {
            out.append(html, last, m.start());
            last = m.end();
            boolean close = !m.group(1).isEmpty();
            String tag = m.group(2).toLowerCase(Locale.ROOT);
            switch (tag) {
                case "ol", "ul" -> {
                    if (close) {
                        lists.poll();
                    } else {
                        lists.push(new int[]{"ol".equals(tag) ? 0 : -1});
                    }
                    out.append('\n');
                }
                case "li" -> {
                    if (!close) {
                        int[] list = lists.peek();
                        out.append('\n').append(list == null || list[0] < 0 ? "• " : ++list[0] + ". ");
                    }
                }
                case "br", "p", "div", "tr", "h1", "h2", "h3", "h4", "h5", "h6" -> out.append('\n');
                default -> {
                    // 其他标签（加粗、字体等）只去掉标签
                }
            }
        }
        out.append(html.substring(last));
        return HtmlUtil.unescape(out.toString()).replace('\u00a0', ' ').lines()
                .map(String::strip)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.joining("\n"));
    }
}
