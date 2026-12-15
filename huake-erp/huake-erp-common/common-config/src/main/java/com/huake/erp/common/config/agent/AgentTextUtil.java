package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;

import java.util.stream.Collectors;

/**
 * AI Agent 返回文本清理工具
 *
 * @author kian
 * @since 2026-10-21
 */
public final class AgentTextUtil {

    private AgentTextUtil() {
    }

    /**
     * 去掉逗号分隔值中的空段（ERP 按固定槽位存储，如 "a,b,,,"）
     *
     * @param value 原始值
     * @return 清理后的值；全空时返回空串
     */
    public static String joinNonBlank(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return value;
        }
        return CharSequenceUtil.split(value, ',').stream()
                .map(String::trim)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.joining(","));
    }
}
