package com.huake.erp.agent.field;

import cn.hutool.core.text.CharSequenceUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 写操作的字段输入：先放旧版 CLI 的独立参数，再用 fields（--set）覆盖
 *
 * @author kian
 * @since 2026-10-30
 */
public final class AgentFieldInput {

    private final Map<String, String> values = new LinkedHashMap<>();

    /**
     * 放入一个字段，空值忽略
     *
     * @param key   字段键
     * @param value 取值（数字等按文本处理）
     * @return 本对象
     */
    public AgentFieldInput put(String key, Object value) {
        if (value != null && CharSequenceUtil.isNotBlank(String.valueOf(value))) {
            values.put(key, String.valueOf(value));
        }
        return this;
    }

    /**
     * 合并 fields 并返回最终输入，fields 中的同名字段优先
     *
     * @param fields 字段键 → 取值，可为 null
     * @return 字段输入
     */
    public Map<String, String> with(Map<String, String> fields) {
        if (fields != null) {
            values.putAll(fields);
        }
        return values;
    }
}
