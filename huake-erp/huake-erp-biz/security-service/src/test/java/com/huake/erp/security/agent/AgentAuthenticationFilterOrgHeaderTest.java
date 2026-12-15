package com.huake.erp.security.agent;

import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 认证通过的 /agent/** 响应都回传本次请求生效的组织；版本过低的 CLI 仍能读取版本信息以便升级
 *
 * @author kian
 * @since 2026-11-10
 */
class AgentAuthenticationFilterOrgHeaderTest {

    private static final long ORG_ID = 2111983604097548288L;

    private static final String ORG_NAME = "西安盖文生物科技有限公司";

    private AgentAuthenticationFilter filter(SecurityUserInfo user) {
        return filter(user, "0.1.0");
    }

    private AgentAuthenticationFilter filter(SecurityUserInfo user, String minCliVersion) {
        AgentTokenService tokenService = mock(AgentTokenService.class);
        AgentAuthRespDto auth = new AgentAuthRespDto();
        auth.setTokenId(1L);
        auth.setUser(user);
        when(tokenService.authenticate(anyString(), anyLong(), any(), anyInt())).thenReturn(auth);
        AgentRateLimiter limiter = mock(AgentRateLimiter.class);
        when(limiter.tryEnter()).thenReturn(true);
        return new AgentAuthenticationFilter(tokenService, limiter, mock(MessageSource.class), minCliVersion);
    }

    private static SecurityUserInfo user(String orgName) {
        SecurityUserInfo user = new SecurityUserInfo();
        user.setUserId(10L);
        user.setOrgId(ORG_ID);
        user.setOrgName(orgName);
        return user;
    }

    private static MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setServletPath(path);
        request.addHeader(AgentCons.API_KEY_HEADER, "jf_test");
        request.addHeader(AgentCons.ORG_ID_HEADER, String.valueOf(ORG_ID));
        request.addHeader(AgentCons.CLI_VERSION_HEADER, "0.4.0");
        return request;
    }

    @Test
    void everyAgentPathCarriesOrgIdAndName() throws Exception {
        AgentAuthenticationFilter filter = filter(user(ORG_NAME));
        for (String path : List.of("/agent/customer/list", "/agent/customer/create", "/agent/product/list",
                "/agent/supplier/get", "/agent/meta/whoami", "/agent/meta/capabilities")) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            boolean[] passed = {false};
            filter.doFilter(request(path), response, (req, resp) -> passed[0] = true);
            assertTrue(passed[0], path);
            assertEquals(String.valueOf(ORG_ID), response.getHeader(AgentCons.ORG_ID_HEADER), path);
            assertEquals(ORG_NAME, URLDecoder.decode(response.getHeader(AgentCons.ORG_NAME_HEADER), StandardCharsets.UTF_8), path);
        }
    }

    @Test
    void blankOrgNameOnlySendsId() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter(user(null)).doFilter(request("/agent/customer/list"), response, (req, resp) -> { });
        assertEquals(String.valueOf(ORG_ID), response.getHeader(AgentCons.ORG_ID_HEADER));
        assertNull(response.getHeader(AgentCons.ORG_NAME_HEADER));
    }

    @Test
    void rejectedRequestCarriesNoOrg() throws Exception {
        MockHttpServletRequest request = request("/agent/customer/list");
        request.removeHeader(AgentCons.ORG_ID_HEADER);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter(user(ORG_NAME)).doFilter(request, response, (req, resp) -> { });
        assertEquals(400, response.getStatus());
        assertNull(response.getHeader(AgentCons.ORG_NAME_HEADER));
    }

    @Test
    void outdatedCliCanStillReadVersionToUpgrade() throws Exception {
        AgentAuthenticationFilter filter = filter(user(ORG_NAME), "0.5.0");
        MockHttpServletResponse business = new MockHttpServletResponse();
        filter.doFilter(request("/agent/customer/list"), business, (req, resp) -> { });
        assertEquals(426, business.getStatus());

        MockHttpServletResponse version = new MockHttpServletResponse();
        boolean[] passed = {false};
        filter.doFilter(request("/agent/meta/version"), version, (req, resp) -> passed[0] = true);
        assertTrue(passed[0]);
        assertEquals(200, version.getStatus());
    }
}
