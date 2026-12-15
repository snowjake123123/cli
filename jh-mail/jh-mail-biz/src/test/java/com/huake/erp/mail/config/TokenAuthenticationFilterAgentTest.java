package com.huake.erp.mail.config;

import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.api.feign.RemoteAgentSecurityService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 邮件服务 Agent 认证：认证结果短缓存、账号级限流、回传生效组织
 */
class TokenAuthenticationFilterAgentTest {

    private TokenAuthenticationFilter filter;

    private RemoteAgentSecurityService remote;

    private AgentRateLimiter limiter;

    @BeforeEach
    void setUp() {
        filter = new TokenAuthenticationFilter();
        remote = mock(RemoteAgentSecurityService.class);
        limiter = mock(AgentRateLimiter.class);
        when(limiter.tryEnter()).thenReturn(true);
        SecurityUserInfo user = new SecurityUserInfo();
        user.setUserId(1L);
        user.setAccountId(10L);
        user.setOrgId(100L);
        user.setOrgName("西安盖文生物科技有限公司");
        AgentAuthRespDto auth = new AgentAuthRespDto();
        auth.setTokenId(5L);
        auth.setUser(user);
        when(remote.authenticate(any())).thenReturn(BaseResult.ofSuccess(auth));
        ReflectionTestUtils.setField(filter, "remoteAgentSecurityService", remote);
        ReflectionTestUtils.setField(filter, "agentRateLimiter", limiter);
        ReflectionTestUtils.setField(filter, "agentCliMinVersion", "");
        ReflectionTestUtils.setField(filter, "agentAuthCacheSeconds", 30L);
        ReflectionTestUtils.setField(filter, "agentAuthCacheMaxEntries", 100);
    }

    private MockHttpServletResponse call(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/agent/mail/accounts");
        request.setServletPath("/agent/mail/accounts");
        request.addHeader("X-API-Key", token);
        request.addHeader("X-Jiufire-Org-Id", "100");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void authResultIsCachedPerTokenAndOrg() throws Exception {
        assertEquals(200, call("jf_a").getStatus());
        assertEquals(200, call("jf_a").getStatus());
        verify(remote, times(1)).authenticate(any());
        call("jf_b");
        verify(remote, times(2)).authenticate(any());
        verify(limiter, times(3)).acquireAccount(anyLong(), anyInt());
        verify(limiter, times(3)).leave();
    }

    @Test
    void responseCarriesRequestOrg() throws Exception {
        MockHttpServletResponse response = call("jf_a");
        assertEquals("100", response.getHeader("X-Jiufire-Org-Id"));
        assertEquals("西安盖文生物科技有限公司", URLDecoder.decode(response.getHeader("X-Jiufire-Org-Name"), StandardCharsets.UTF_8));
    }

    @Test
    void accountLimitReturns429WithRetryAfter() throws Exception {
        when(limiter.acquireAccount(anyLong(), anyInt())).thenReturn(42L);
        MockHttpServletResponse response = call("jf_a");
        assertEquals(429, response.getStatus());
        assertEquals("42", response.getHeader("Retry-After"));
        verify(limiter, times(1)).leave();
    }

    @Test
    void concurrencyLimitRejectsBeforeAuthentication() throws Exception {
        when(limiter.tryEnter()).thenReturn(false);
        MockHttpServletResponse response = call("jf_a");
        assertEquals(429, response.getStatus());
        assertNotNull(response.getHeader("Retry-After"));
        verify(remote, times(0)).authenticate(any());
    }
}
