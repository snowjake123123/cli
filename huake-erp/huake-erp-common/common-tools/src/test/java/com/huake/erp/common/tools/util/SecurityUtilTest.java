package com.huake.erp.common.tools.util;

import cn.hutool.core.map.MapUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * 验证组织业务使用的认证身份。
 *
 * @author kian
 */
public class SecurityUtilTest {

    private static final Map<String, Object> REDIS_STORE = new HashMap<>();

    @BeforeClass
    public static void initRedisBean() {
        @SuppressWarnings("unchecked")
        ValueOperations<Object, Object> ops = (ValueOperations<Object, Object>) Proxy.newProxyInstance(
                SecurityUtilTest.class.getClassLoader(),
                new Class<?>[]{ValueOperations.class},
                (proxy, method, args) -> "get".equals(method.getName()) && args != null && args.length == 1
                        ? REDIS_STORE.get(String.valueOf(args[0])) : null);
        RedisTemplate<Object, Object> template = new RedisTemplate<>() {
            @Override
            public void afterPropertiesSet() {
            }

            @Override
            public ValueOperations<Object, Object> opsForValue() {
                return ops;
            }
        };
        GenericApplicationContext ctx = new GenericApplicationContext();
        ctx.registerBean("redisTemplate", RedisTemplate.class, () -> template);
        ctx.refresh();
        new SpringUtil().setApplicationContext(ctx);
    }

    @After
    public void clear() {
        SecurityUtil.clearUser();
        RequestContextHolder.resetRequestAttributes();
        REDIS_STORE.clear();
    }

    @Test
    public void requiresMatchingPrincipalAndNonAdminOrganization() {
        SecurityUserInfo user = SecurityUserInfo.build(1L, 2L, 3L);
        SecurityUtil.setUser(user);
        assertSame(user, SecurityUtil.authenticatedOrgUser());
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(1L, 4L, 3L));
        assertNull(SecurityUtil.authenticatedOrgUser());
        SecurityUtil.setUser(user);
        user.setIsTenantAdmin(true);
        assertNull(SecurityUtil.authenticatedOrgUser());
    }

    @Test
    public void setUserInChildThreadDoesNotMutateSharedInheritableParentContext() throws Exception {
        String prevStrategy = System.getProperty(SecurityContextHolder.SYSTEM_PROPERTY);
        SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
        try {
            SecurityUserInfo parent = SecurityUserInfo.build(1L, 2L, 3L);
            SecurityUserInfo original = SecurityUserInfo.build(1L, 2L, 3L);
            parent.setOriginalUser(original);
            SecurityUtil.setUser(parent);
            assertSame(parent, SecurityUtil.authenticatedOrgUser());

            // 模拟后台线程池在 InheritableThreadLocal 下切换为不含 originalUser 的单据创建人身份；
            // 工作线程在提交时由本线程创建，继承本线程的上下文
            ExecutorService child = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(),
                    task -> new Thread(task, "security-util-test-child"));
            try {
                child.submit(() -> {
                    SecurityUserInfo synthetic = SecurityUserInfo.build(1L, 2L, 3L);
                    SecurityUtil.setUser(synthetic);
                    assertEquals(3L, SecurityUtil.authenticatedOrgUser().getUserId().longValue());
                    SecurityUtil.clearUser();
                }).get();
            } finally {
                child.shutdown();
            }

            // 父 HTTP 请求线程的 SecurityContext 和 authenticatedOrgUser 必须完好无损
            assertSame(parent, SecurityUtil.authenticatedOrgUser());
            assertSame(parent, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        } finally {
            SecurityUtil.clearUser();
            SecurityContextHolder.setStrategyName(prevStrategy == null
                    ? SecurityContextHolder.MODE_THREADLOCAL : prevStrategy);
        }
    }

    @Test
    public void feignPrincipalRequiresMatchingOnlineRedisSession() {
        SecurityUserInfo onlineOrg = SecurityUserInfo.build(1L, 2L, 3L);
        SecurityUserInfo onlineAdmin = SecurityUserInfo.build(1L, 2L, 9L);
        onlineAdmin.setIsTenantAdmin(true);
        REDIS_STORE.put(SecCacheKey.ACCESS_USER + "tok-org", onlineOrg);
        REDIS_STORE.put(SecCacheKey.ACCESS_USER + "tok-admin", onlineAdmin);

        SecurityCurrentUser feignOrg = onlineOrg.getCurrentUser();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(feignOrg, null, Collections.emptyList()));

        // (a) 有效 Bearer 令牌 + 匹配的非管理员组织用户 -> 放行并缓存请求属性
        HttpServletRequest validReq = mockRequest(SecurityCons.TOKEN_PREFIX + "tok-org");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(validReq));
        assertSame(onlineOrg, SecurityUtil.authenticatedOrgUser());

        // (b) 令牌指向租户管理员 -> 拒绝
        REDIS_STORE.put(SecCacheKey.ACCESS_USER + "tok-admin", onlineAdmin);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(onlineAdmin.getCurrentUser(), null, Collections.emptyList()));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(mockRequest(SecurityCons.TOKEN_PREFIX + "tok-admin")));
        assertNull(SecurityUtil.authenticatedOrgUser());

        // (c) 缺少 Authorization 时即使 HuakeSecurityContextHolder 有无令牌拼装用户（isTenantAdmin 默认 false）也必须拒绝
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(feignOrg, null, Collections.emptyList()));
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(1L, 2L, 3L));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(mockRequest(null)));
        assertNull(SecurityUtil.authenticatedOrgUser());

        // (d) SecurityCurrentUser 与 Redis 在线会话组织/用户不一致 -> 拒绝
        SecurityCurrentUser mismatched = onlineOrg.getCurrentUser();
        mismatched.setOrgId(99L);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(mismatched, null, Collections.emptyList()));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(mockRequest(SecurityCons.TOKEN_PREFIX + "tok-org")));
        assertNull(SecurityUtil.authenticatedOrgUser());
    }

    private static HttpServletRequest mockRequest(String authorization) {
        Map<String, Object> attrs = MapUtil.newHashMap(2);
        Map<String, String> headers = authorization == null ? Map.of() : Map.of(SecurityCons.AUTHORIZATION, authorization);
        return (HttpServletRequest) Proxy.newProxyInstance(
                SecurityUtilTest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getHeaderNames" -> Collections.enumeration(headers.keySet());
                    case "getHeader" -> headers.get(String.valueOf(args[0]));
                    case "getAttribute" -> attrs.get(String.valueOf(args[0]));
                    case "setAttribute" -> {
                        attrs.put(String.valueOf(args[0]), args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> {
                        attrs.remove(String.valueOf(args[0]));
                        yield null;
                    }
                    default -> null;
                });
    }
}
