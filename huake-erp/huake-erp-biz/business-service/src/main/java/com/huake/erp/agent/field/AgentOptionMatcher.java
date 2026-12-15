package com.huake.erp.agent.field;

import cn.hutool.core.text.CharSequenceUtil;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 可选值匹配：只接受唯一的精确匹配，不做模糊猜测；模糊结果只作为候选提示
 *
 * @author kian
 * @since 2026-10-30
 */
public final class AgentOptionMatcher {

    /** 候选提示最多条数 */
    public static final int CANDIDATE_LIMIT = 10;

    private AgentOptionMatcher() {
    }

    /**
     * 精确匹配：取值、中文名、英文名任一相等（忽略大小写与首尾空格），且只命中一个
     */
    public static AgentOption exact(String raw, List<AgentOption> options) {
        String key = normalize(raw);
        if (key.isEmpty() || options == null) {
            return null;
        }
        List<AgentOption> hits = options.stream().filter(o -> key.equals(normalize(o.getValue()))).toList();
        if (hits.size() == 1) {
            return hits.get(0);
        }
        hits = options.stream().filter(o -> key.equals(normalize(o.getLabel())) || key.equals(normalize(o.getLabelEn()))).toList();
        return hits.size() == 1 ? hits.get(0) : null;
    }

    /**
     * 相近候选：名称包含输入或输入包含名称；输入为空时返回前若干项
     */
    public static List<String> candidates(String raw, List<AgentOption> options) {
        if (options == null || options.isEmpty()) {
            return List.of();
        }
        String key = normalize(raw);
        return options.stream()
                .filter(o -> key.isEmpty() || contains(o.getLabel(), key) || contains(o.getLabelEn(), key))
                .limit(CANDIDATE_LIMIT)
                .map(o -> o.display() + " = " + o.getValue())
                .toList();
    }

    private static boolean contains(String text, String key) {
        String t = normalize(text);
        return !t.isEmpty() && (t.contains(key) || key.contains(t));
    }

    static String normalize(String text) {
        return CharSequenceUtil.isBlank(text) ? "" : Objects.requireNonNull(text).trim().toLowerCase(Locale.ROOT);
    }
}
