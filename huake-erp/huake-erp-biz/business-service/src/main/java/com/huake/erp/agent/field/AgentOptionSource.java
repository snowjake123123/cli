package com.huake.erp.agent.field;

import java.util.List;
import java.util.Map;

/**
 * 字段取值来源（字典、辅助资料、基础资料、国家地区、档案等）
 *
 * @author kian
 * @since 2026-10-30
 */
public interface AgentOptionSource {

    /** 来源名称，如“国家地区”“辅助资料-客户来源” */
    String name();

    /**
     * 全部可选值
     *
     * @param resolved 已解析的字段（依赖字段，如省州依赖国家）
     * @return 可选值；依赖字段未解析时返回空
     */
    List<AgentOption> options(Map<String, AgentFieldValue> resolved);

    /**
     * 精确匹配一个值；默认在全部可选值中按取值、中文名、英文名（忽略大小写与首尾空格）匹配，命中多个视为无法确定
     *
     * @param raw      传入的值
     * @param resolved 已解析的字段
     * @return 唯一命中的选项；未命中或命中多个返回 null
     */
    default AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
        return AgentOptionMatcher.exact(raw, options(resolved));
    }
}
