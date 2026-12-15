package com.huake.erp.common.ai.mail;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.config.FeignAuthenticationFilter;
import com.huake.erp.common.config.auth.AuthInterceptor;
import com.huake.erp.common.config.auth.IgnoreAuthPath;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 往来邮件上下文只给服务间调用：没有 Feign 内部标识头或在线组织身份的请求不取数
 *
 * @author ai
 * @since 2026-11-20
 */
class MailAiContextControllerTest {

    private final MailAiContextService service = mock(MailAiContextService.class);
    private final MailAiContextController controller = new MailAiContextController(service);

    @Test
    void rejectsCallsWithoutInternalMarker() {
        assertFalse(controller.context(null, new MailAiContextReqVo()).isSuccess());
        assertFalse(controller.context("forged", new MailAiContextReqVo()).isSuccess());
        verify(service, never()).context(any());
    }

    @AfterEach
    void clearUser() {
        SecurityUtil.clearUser();
        HuakeSecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void servesInternalCalls() {
        assertFalse(controller.context("true", new MailAiContextReqVo()).isSuccess());
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 10L, 100L));
        MailAiContextRespVo resp = new MailAiContextRespVo();
        when(service.context(any())).thenReturn(resp);
        BaseResult<MailAiContextRespVo> result = controller.context("true", new MailAiContextReqVo());
        assertTrue(result.isSuccess());
        assertSame(resp, result.getData());
    }

    @Test
    void servesFeignCallsThroughFilterChainAndBlocksTokenlessOrAdminRequests() throws Exception {
        IgnoreAuthPath ignoreAuthPath = mock(IgnoreAuthPath.class);
        when(ignoreAuthPath.isIgnorePath(any())).thenReturn(false);
        FeignAuthenticationFilter feignFilter = new FeignAuthenticationFilter(
                SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE, SecurityCons.SECURITY_CURRENT_USER, ignoreAuthPath);
        AuthInterceptor authInterceptor = new AuthInterceptor();
        ReflectionTestUtils.setField(authInterceptor, "ignoreAuthPath", ignoreAuthPath);

        SecurityUserInfo orgUser = SecurityUserInfo.build(1L, 10L, 100L);
        String encodedOrgUser = Base64.getEncoder().encodeToString(
                JSON.toJSONString(orgUser.getCurrentUser()).getBytes(StandardCharsets.UTF_8));

        MailAiContextRespVo resp = new MailAiContextRespVo();
        when(service.context(any())).thenReturn(resp);

        try (MockedStatic<RedisUtil> redisMock = Mockito.mockStatic(RedisUtil.class)) {
            redisMock.when(() -> RedisUtil.strGet(SecCacheKey.ACCESS_USER + "valid-org-tok")).thenReturn(orgUser);

            // 1. 经过 FeignAuthenticationFilter + AuthInterceptor（带在线 Bearer 令牌）-> 放行并取数
            MockHttpServletRequest validReq = new MockHttpServletRequest("POST", "/internal/mail-ai/context");
            validReq.addHeader(SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE);
            validReq.addHeader(SecurityCons.SECURITY_CURRENT_USER, encodedOrgUser);
            validReq.addHeader(SecurityCons.AUTHORIZATION, SecurityCons.TOKEN_PREFIX + "valid-org-tok");
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(validReq));
            feignFilter.doFilter(validReq, new MockHttpServletResponse(), new MockFilterChain());
            assertTrue(authInterceptor.preHandle(validReq, new MockHttpServletResponse(), new Object()));
            BaseResult<MailAiContextRespVo> ok = controller.context(SecurityCons.FEIGN_REQUEST_VALUE, new MailAiContextReqVo());
            assertTrue(ok.isSuccess());
            assertSame(resp, ok.getData());

            SecurityUtil.clearUser();
            HuakeSecurityContextHolder.clearContext();

            // 2. 无 Bearer 令牌时即使 AuthInterceptor 按头拼出简略用户（isTenantAdmin 默认 false）也必须拦截
            MockHttpServletRequest tokenlessReq = new MockHttpServletRequest("POST", "/internal/mail-ai/context");
            tokenlessReq.addHeader(SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE);
            tokenlessReq.addHeader(SecurityCons.SECURITY_CURRENT_USER, encodedOrgUser);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(tokenlessReq));
            feignFilter.doFilter(tokenlessReq, new MockHttpServletResponse(), new MockFilterChain());
            assertTrue(authInterceptor.preHandle(tokenlessReq, new MockHttpServletResponse(), new Object()));
            assertFalse(controller.context(SecurityCons.FEIGN_REQUEST_VALUE, new MailAiContextReqVo()).isSuccess());

            SecurityUtil.clearUser();
            HuakeSecurityContextHolder.clearContext();

            // 3. 在线会话属于租户管理员时必须拦截
            SecurityUserInfo adminUser = SecurityUserInfo.build(1L, 10L, 100L);
            adminUser.setIsTenantAdmin(true);
            redisMock.when(() -> RedisUtil.strGet(SecCacheKey.ACCESS_USER + "admin-tok")).thenReturn(adminUser);
            MockHttpServletRequest adminReq = new MockHttpServletRequest("POST", "/internal/mail-ai/context");
            adminReq.addHeader(SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE);
            adminReq.addHeader(SecurityCons.SECURITY_CURRENT_USER, encodedOrgUser);
            adminReq.addHeader(SecurityCons.AUTHORIZATION, SecurityCons.TOKEN_PREFIX + "admin-tok");
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(adminReq));
            feignFilter.doFilter(adminReq, new MockHttpServletResponse(), new MockFilterChain());
            assertTrue(authInterceptor.preHandle(adminReq, new MockHttpServletResponse(), new Object()));
            assertFalse(controller.context(SecurityCons.FEIGN_REQUEST_VALUE, new MailAiContextReqVo()).isSuccess());
        }
    }
}
