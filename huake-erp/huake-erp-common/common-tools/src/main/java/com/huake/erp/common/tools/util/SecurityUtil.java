package com.huake.erp.common.tools.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 从security 中获取用户的工具类
 *
 * @author Liuzy
 * @since 2022-12-01
 */
@Slf4j
public final class SecurityUtil {
    /**
     * 当前请求的用户
     */
    private static final String CURRENT_REQUEST_USER = "CURRENT_REQUEST_USER";

    private SecurityUtil() {
    }

    /**
     * 为新登录记录组织会话版本，并禁止在本位币切换冻结期间签发会话。
     *
     * @param userInfo 即将写入缓存的用户信息
     */
    public static void prepareBaseCurrencySession(SecurityUserInfo userInfo) {
        // 先读取版本再检查冻结，检查后的并发切换仍会使本次旧版本会话失效。
        String versionKey = SecCacheKey.ORG_BASE_CURRENCY_SESSION_VERSION
                + userInfo.getTenantId() + ":" + userInfo.getOrgId();
        userInfo.setBaseCurrencySessionVersion(RedisUtil.strGet(versionKey));
        if (RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + userInfo.getOrgId())) {
            throw new BearerTokenException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getMessage(),
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getCode());
        }
        if (RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_SWITCH_FROZEN + userInfo.getOrgId())) {
            throw new BearerTokenException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN.getMessage(),
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN.getCode());
        }
    }

    /**
     * 根据jwt 获取当前用户
     *
     * @param token jwtToken
     * @return {@link SecurityUserInfo}
     */
    private static SecurityUserInfo getUser(String token) {
        if (CharSequenceUtil.isNotBlank(token) && CharSequenceUtil.startWith(token, SecurityCons.TOKEN_PREFIX)) {
            token = token.replace(SecurityCons.TOKEN_PREFIX, "");
        }
        return RedisUtil.strGet(SecCacheKey.ACCESS_USER + token);
    }

    /**
     * 根据Http request 获取当前用户
     *
     * @param request HttpServletRequest
     * @return {@link SecurityUserInfo}
     */
    public static SecurityUserInfo getUser(HttpServletRequest request) {
        var token = HuakeTokenUtil.getToken(request);
        return getUser(token);
    }

    /**
     * 获取当前登录用户
     *
     * @return {@link SecurityUserInfo}
     */
    public static SecurityUserInfo getUser() {
        String threadName = Thread.currentThread().getName();

        if (threadName.startsWith(CommonConstants.COMMON_THREAD_POOL_PREFIX)
                || threadName.startsWith(CommonConstants.MAIL_THREAD_POOL_PREFIX)) {
            ThreadTokenStoreStrategy strategy = ThreadTokenStoreStrategy.getInstance();
            String token = strategy.getCurrentRequest();
            if (StrUtil.isNotBlank(token)) {
                return SecurityUtil.getUser(token);
            }
        }

        SecurityUserInfo securityUserInfo = HuakeSecurityContextHolder.getContext();
        if (Objects.nonNull(securityUserInfo)) {
            return securityUserInfo;
        }

        try {
            HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            Object securityUserAttr = request.getAttribute(CURRENT_REQUEST_USER);
            if (ObjectUtil.isNotNull(securityUserAttr)) {
                return (SecurityUserInfo) securityUserAttr;
            } else {
                SecurityUserInfo user = getUser(request);
                request.setAttribute(CURRENT_REQUEST_USER, user);
                return user;
            }
        } catch (Exception ex) {
            throw new AccountException("user credentials have expired!!!", AuthErrorCode.CERTIFICATE_EXPIRE.getCode());
        }
    }

    /**
     * 取经过认证的组织业务用户。内部调用时也必须携带可验证的在线会话令牌，不信任无令牌的简略身份。
     */
    public static SecurityUserInfo authenticatedOrgUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        if (auth.getPrincipal() instanceof SecurityUserInfo principal) {
            if (!isOrgUser(principal)) {
                return null;
            }
            SecurityUserInfo user;
            try {
                user = getUser();
            } catch (AccountException e) {
                return null;
            }
            return matchesAuthenticatedUser(principal.getTenantId(), principal.getOrgId(), principal.getUserId(),
                    originalUserId(principal), user);
        }
        if (auth.getPrincipal() instanceof SecurityCurrentUser feignPrincipal) {
            if (feignPrincipal.getTenantId() == null || feignPrincipal.getOrgId() == null
                    || feignPrincipal.getUserId() == null) {
                return null;
            }
            HttpServletRequest request = currentRequest();
            if (request == null) {
                return null;
            }
            SecurityUserInfo user;
            try {
                // 内部 Feign 调用必须按请求头真实 Bearer 令牌回查 Redis 在线会话，绝不回退 AuthInterceptor 的无令牌简略身份
                user = getUser(request);
            } catch (RuntimeException e) {
                return null;
            }
            SecurityUserInfo verified = matchesAuthenticatedUser(feignPrincipal.getTenantId(),
                    feignPrincipal.getOrgId(), feignPrincipal.getUserId(), feignPrincipal.getOriginalUserId(), user);
            if (verified != null) {
                request.setAttribute(CURRENT_REQUEST_USER, verified);
            }
            return verified;
        }
        return null;
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private static SecurityUserInfo matchesAuthenticatedUser(Long expectedTenantId, Long expectedOrgId,
                                                             Long expectedUserId, Long expectedOriginalUserId,
                                                             SecurityUserInfo user) {
        if (!isOrgUser(user) || !expectedTenantId.equals(user.getTenantId())
                || !expectedOrgId.equals(user.getOrgId()) || !expectedUserId.equals(user.getUserId())
                || !Objects.equals(expectedOriginalUserId, originalUserId(user))) {
            return null;
        }
        SimpleUserInfo simple = SimpleUserContextHolder.getContext();
        boolean simpleMismatch = simple != null && (!expectedTenantId.equals(simple.getTenantId())
                || !expectedOrgId.equals(simple.getOrgId()) || !expectedUserId.equals(simple.getUserId()));
        if (simpleMismatch) {
            return null;
        }
        return user;
    }

    private static Long originalUserId(SecurityUserInfo user) {
        return user == null || user.getOriginalUser() == null ? null : user.getOriginalUser().getUserId();
    }

    private static boolean isOrgUser(SecurityUserInfo user) {
        return user != null && user.getTenantId() != null && user.getOrgId() != null && user.getUserId() != null
                && Boolean.FALSE.equals(user.getIsTenantAdmin())
                && (user.getOriginalUser() == null || !Boolean.TRUE.equals(user.getOriginalUser().getIsTenantAdmin()));
    }

    /**
     * 设置当前登录用户
     *
     * <p>必须单次原子覆盖 authentication，禁止 clearContext 后二次读取：
     * InheritableThreadLocal 策略下并行子线程共享同一 SecurityContext 对象，
     * 一个线程 clearContext 后另一线程读到瞬态 null 会抛 NPE（成本事实并行拉取实测复现）。</p>
     */
    public static void setUser(SecurityUserInfo securityUserInfo) {
        UsernamePasswordAuthenticationToken authenticationToken =
                UsernamePasswordAuthenticationToken.authenticated(securityUserInfo,
                        securityUserInfo.getPassword(), securityUserInfo.getAuthorities());
        // 发布全新 SecurityContext 实例而非原地修改 getContext()：
        // TransmittableThreadLocal/InheritableThreadLocal 下父子线程可能共享同一 SecurityContextImpl 引用，
        // 原地 setAuthentication 会污染父 HTTP 请求线程的认证身份；新建后一次性 setContext 既无瞬态 null 又彻底隔离。
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authenticationToken);
        SecurityContextHolder.setContext(context);

        // 同时设置到HuakeSecurityContextHolder，确保异步/线程池环境下通过 SecurityUtil.getUser() 读取一致
        // 注意：不在此处写入 SimpleUserContextHolder，避免仅清理 Spring/Huake 上下文的过滤器（如 AgentAuthenticationFilter）在线程复用时残留 SimpleUser
        HuakeSecurityContextHolder.setContext(securityUserInfo);
    }

    /**
     * 根据 jwt token设置当前登录用户
     */
    public static void setUser(String token) {
        if (StrUtil.isEmpty(token)) {
            log.warn("token is empty");
            return;
        }
        SecurityUserInfo securityUserInfo = getUser(token);

        if (securityUserInfo == null) {
            log.warn("根据token：{}没有从redis中查询到对应的用户信息。", token);
            return;
        }
        setUser(securityUserInfo);
    }

    /**
     * 清除当前登录用户信息
     */
    public static void clearUser() {
        // 清除Spring Security上下文
        SecurityContextHolder.clearContext();

        // 清除HuakeSecurityContextHolder与SimpleUserContextHolder中的用户信息
        HuakeSecurityContextHolder.clearContext();
        SimpleUserContextHolder.clearContext();

        // 如果存在HTTP请求上下文，也清除request attribute
        try {
            HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            request.removeAttribute(CURRENT_REQUEST_USER);
        } catch (Exception ex) {
            // 没有HTTP请求上下文时忽略
            log.debug("No HTTP request context available, skipping request attribute clearing");
        }
    }


    public static void reSetAuth(Set<Long> userIds, String accountPhone) {
        try {
            HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            String accountToAccessApp = SecCacheKey.ACCOUNT_TO_ACCESS_APP;
            String accountToAccessPc = SecCacheKey.ACCOUNT_TO_ACCESS_PC;
            batchReSetAuth(userIds, accountPhone, request, accountToAccessApp);
            batchReSetAuth(userIds, accountPhone, request, accountToAccessPc);
        } catch (Exception ex) {
            log.error("SecurityUtil-清理用户权限失败");
        }
    }

    private static void batchReSetAuth(Set<Long> userIds, String accountPhone, HttpServletRequest request, String keyPrefix) {
        for (Long userId : userIds) {
            Object objToken = RedisUtil.strGet(keyPrefix + userId);
            if (Objects.isNull(objToken)) {
                continue;
            }
            String token = (String) BeanUtil.beanToMap(objToken, "token").get("token");
            if (CharSequenceUtil.isBlank(token)) {
                //证明正在修改的用户没有登陆或者登录用户信息还在缓存中存在
                return;
            }
            var userService = SpringUtil.getBean("securityUserInfoService");
            request.setAttribute("userId", userId);
            SecurityUserInfo securityUserInfo = ReflectUtil.invoke(userService, "loadUserByUsername", accountPhone);
            securityUserInfo.setAccessToken(token);
            SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(securityUserInfo, SecurityUserInfo.class);
            securityUserInfo.setOriginalUser(originalUserInfo);
            RedisUtil.strSet(SecCacheKey.ACCESS_USER + token, securityUserInfo);
            RedisUtil.strSet(SecCacheKey.SIMPLE_USER + token, SimpleUserInfo.from(securityUserInfo));
        }
    }


    /**
     * 当删除或禁用用时候移除用户认证信息
     */
    public static void removeUserAuth(Long userId) {
        var successHandler = SpringUtil.getBean("successHandler");
        try {
            ReflectUtil.invoke(successHandler, "removeLoginUserAuth", userId);
        } catch (Exception ex) {
            log.warn("移除当前用户认证出现异常");
        }
    }


    /**
     * 判断当前登录用户是否是检查登录用户
     *
     * @return
     */
    public static boolean isCheckLoginUser() {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        if (userInfo != null) {
            SecurityUserInfo originalUser = userInfo.getOriginalUser();
            if (originalUser != null && !Objects.equals(originalUser.getUserId(), userInfo.getUserId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 将用户信息字符串转换为SecurityUserInfo对象
     *
     * @param userInfo 用户信息JSON字符串
     * @param clazz    MQ用户类型的Class对象
     * @param <T>      MQ用户类型泛型
     * @return SecurityUserInfo对象
     */
    public static <T> SecurityUserInfo parseUserInfo(String userInfo, Class<T> clazz) {
        SecurityUserInfo user = new SecurityUserInfo();
        if (StrUtil.isNotEmpty(userInfo)) {
            T mqUser = JSON.parseObject(userInfo, clazz);
            BeanUtil.copyProperties(mqUser, user);
        }
        return user;
    }


    /**
     * 获取不存在的token
     */
    public static List<String> getNotExistsTokens(Set<String> tokens) {

        if (CollUtil.isEmpty(tokens)) {
            return Collections.emptyList();
        }

        List<String> fullTokens = tokens.stream().map(token -> SecCacheKey.ACCESS_USER + token).toList();

        if (CollUtil.isEmpty(tokens)) {
            return Collections.emptyList();
        }

        return RedisUtil.getNotExistsKeys(fullTokens);
    }

    // ==================== SimpleUserInfo 轻量级用户缓存 ====================

    /**
     * 根据token获取轻量级用户信息
     */
    public static SimpleUserInfo getSimpleUser(String token) {
        if (CharSequenceUtil.isBlank(token)) {
            return null;
        }
        if (CharSequenceUtil.startWith(token, SecurityCons.TOKEN_PREFIX)) {
            token = token.replace(SecurityCons.TOKEN_PREFIX, "");
        }
        return RedisUtil.strGet(SecCacheKey.SIMPLE_USER + token);
    }

    /**
     * 从当前请求获取轻量级用户信息
     */
    public static SimpleUserInfo getSimpleUser() {

        SimpleUserInfo context = SimpleUserContextHolder.getContext();
        if (context != null) {
            return context;
        }

        SecurityUserInfo securityUserInfo = HuakeSecurityContextHolder.getContext();
        if (Objects.nonNull(securityUserInfo)) {
            return SimpleUserInfo.from(securityUserInfo);
        }

        try {
            HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            String token = HuakeTokenUtil.getToken(request);
            return getSimpleUser(token);
        } catch (Exception ex) {
            return new SimpleUserInfo();
        }
    }

    /**
     * 获取原始用户的轻量级用户信息
     */
    public static SimpleUserInfo getOriginSimpleUser() {
        SimpleUserInfo simpleUser = getSimpleUser();
        if (Objects.isNull(simpleUser) || Objects.isNull(simpleUser.getOriginalUserId())) {
            return new SimpleUserInfo();
        }

        SimpleUserInfo originUser = new SimpleUserInfo();
        originUser.setUserId(simpleUser.getOriginalUserId());
        originUser.setRealName(simpleUser.getOriginalRealName());
        originUser.setUserNo(simpleUser.getOriginalUserNo());
        originUser.setOrgId(simpleUser.getOriginalOrgId());
        originUser.setTenantId(simpleUser.getTenantId());
        originUser.setLang(simpleUser.getLang());
        originUser.setOriginalUserId(simpleUser.getOriginalUserId());
        originUser.setOriginalRealName(simpleUser.getOriginalRealName());
        originUser.setOriginalUserNo(simpleUser.getOriginalUserNo());
        originUser.setOriginalAccountId(simpleUser.getOriginalAccountId());
        originUser.setOriginalOrgId(simpleUser.getOriginalOrgId());
        return originUser;
    }

    /**
     * 快速获取当前用户ID
     */
    public static Long getCurrentOriginUserId() {
        SimpleUserInfo info = getOriginSimpleUser();
        return info.getUserId();
    }
    /**
     * 快速获取当前用户ID
     */
    public static Long getCurrentUserId() {
        SimpleUserInfo info = getSimpleUser();
        return info != null ? info.getUserId() : null;
    }

    /**
     * 快速获取当前租户ID
     */
    public static Long getCurrentTenantId() {
        SimpleUserInfo info = getSimpleUser();
        return info != null ? info.getTenantId() : null;
    }

    /**
     * 快速获取当前组织ID
     */
    public static Long getCurrentOrgId() {
        SimpleUserInfo info = getSimpleUser();
        return info != null ? info.getOrgId() : null;
    }

    /**
     * 设置语言类型
     */
    public static void setLang(String token, String lang) {
        if (StrUtil.isAllNotEmpty(token, lang)) {
            SimpleUserInfo simpleUser = getSimpleUser(token);
            if (simpleUser != null) {
                simpleUser.setLang(lang);
                RedisUtil.strSet(SecCacheKey.SIMPLE_USER + token, simpleUser);
            }
        }
    }
}
