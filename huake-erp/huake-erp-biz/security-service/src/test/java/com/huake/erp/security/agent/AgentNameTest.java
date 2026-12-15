package com.huake.erp.security.agent;

import com.huake.erp.common.config.agent.AgentRequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Agent 名称解码与规整测试
 */
class AgentNameTest {

    @AfterEach
    void reset() {
        RequestContextHolder.resetRequestAttributes();
    }

    private String agentName(String header) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/agent/crm/customer/page");
        if (header != null) {
            request.addHeader("X-Agent-Name", header);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        return AgentRequestContext.agentName();
    }

    @Test
    void supportedNamesAreNormalized() {
        assertEquals("Claude Code", agentName("claude-code"));
        assertEquals("AccioWork", agentName("AccioWork"));
        assertEquals("千问", agentName("%E5%8D%83%E9%97%AE"));
        assertEquals("千问", agentName("Qwen"));
    }

    @Test
    void unsupportedOrMissingNamesBecomeOther() {
        assertEquals("Other", agentName("%E9%82%AE%E4%BB%B6%E5%B7%A5%E4%BD%9C%E5%8A%A9%E7%90%86"));
        assertEquals("Other", agentName("Cursor"));
        assertEquals("Other", agentName("%ZZ"));
        assertEquals("Other", agentName(null));
    }
}
