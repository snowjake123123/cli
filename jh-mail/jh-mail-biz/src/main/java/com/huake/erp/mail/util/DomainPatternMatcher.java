package com.huake.erp.mail.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 简单的域名匹配器，支持精确匹配与后缀匹配：
 * - "imap.gmail.com"：精确主机名匹配
 * - "*.gmail.com"：匹配 gmail.com 及其子域
 * - "gmail.com"：匹配自身及任意子域
 * - "*"：匹配所有域名
 *
 * @author 杨海生
 * @since 2025年11月14日
 */
public class DomainPatternMatcher {

    private final AtomicReference<List<Rule>> rulesRef = new AtomicReference<>(List.of());

    public void updatePatterns(List<String> patterns) {
        List<Rule> rules = new ArrayList<>();
        if (patterns != null) {
            for (String p : patterns) {
                Rule r = Rule.from(p);
                if (r != null) {
                    rules.add(r);
                }
            }
        }
        rulesRef.set(List.copyOf(rules));
    }

    public boolean matches(String host) {
        if (host == null || host.isEmpty()) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        for (Rule r : rulesRef.get()) {
            if (r.any) {
                return true;
            }
            if (r.suffix) {
                if (h.equals(r.value) || h.endsWith("." + r.value)) {
                    return true;
                }
            } else {
                if (h.equals(r.value)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static final class Rule {
        final boolean any;
        final boolean suffix;
        final String value; // 归一化的小写值（不包含前导 *）。

        Rule(boolean any, boolean suffix, String value) {
            this.any = any;
            this.suffix = suffix;
            this.value = value;
        }

        static Rule from(String raw) {
            if (raw == null) {
                return null;
            }
            String s = raw.trim();
            if (s.isEmpty()) {
                return null;
            }
            s = s.toLowerCase(Locale.ROOT);
            if (Objects.equals(s, "*")) {
                return new Rule(true, true, "");
            }
            if (s.startsWith("*.") && s.length() > 2) {
                return new Rule(false, true, s.substring(2));
            }
            // 将普通域名当作后缀规则处理（既匹配自身也匹配其子域）。
            return new Rule(false, true, s);
        }
    }
}
