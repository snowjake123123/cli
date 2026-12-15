package com.huake.erp.security.agent;

import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.agent.AgentRequestWrapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Agent 请求包装与限流权重测试
 */
class AgentRequestWrapperTest {

    @Test
    void clientMenuKeyIsHiddenUntilServerSetsIt() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/agent/crm/customer/page");
        request.addHeader("MenuKey", "999");
        AgentRequestWrapper wrapper = new AgentRequestWrapper(request);

        wrapper.removeHeader("menukey");
        assertNull(wrapper.getHeader("MenuKey"));
        assertFalse(wrapper.getHeaders("MenuKey").hasMoreElements());
        assertFalse(Collections.list(wrapper.getHeaderNames()).stream().anyMatch("MenuKey"::equalsIgnoreCase));

        wrapper.putHeader("MenuKey", "123");
        assertEquals("123", wrapper.getHeader("menukey"));
    }

    @Test
    void heavyEndpointsWeighMore() {
        assertEquals(3, AgentRateLimiter.weight("/agent/crm/customer/overview"));
        assertEquals(2, AgentRateLimiter.weight("/agent/crm/customer/search"));
        assertEquals(1, AgentRateLimiter.weight("/agent/crm/customer/page"));
    }
}
