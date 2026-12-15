package com.huake.erp.agent.field;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 可选值匹配：只接受唯一精确匹配，模糊结果只作候选
 *
 * @author kian
 * @since 2026-10-30
 */
class AgentOptionMatcherTest {

    private static final List<AgentOption> OPTIONS = List.of(
            new AgentOption("1", "个", "PCS"), new AgentOption("2", "套", "SET"),
            new AgentOption("3", "箱", "CTN"), new AgentOption("4", "纸箱", "CTN"));

    @Test
    void exactByValueThenLabelIgnoringCase() {
        assertEquals("1", AgentOptionMatcher.exact(" pcs ", OPTIONS).getValue());
        assertEquals("2", AgentOptionMatcher.exact("2", OPTIONS).getValue());
        assertEquals("4", AgentOptionMatcher.exact("纸箱", OPTIONS).getValue());
    }

    @Test
    void ambiguousOrFuzzyIsNotMatched() {
        assertNull(AgentOptionMatcher.exact("CTN", OPTIONS));
        assertNull(AgentOptionMatcher.exact("纸", OPTIONS));
        assertNull(AgentOptionMatcher.exact("", OPTIONS));
    }

    @Test
    void candidatesContainSimilarNames() {
        assertEquals(List.of("箱（CTN） = 3", "纸箱（CTN） = 4"), AgentOptionMatcher.candidates("箱", OPTIONS));
        assertEquals(OPTIONS.size(), AgentOptionMatcher.candidates(null, OPTIONS).size());
    }
}
