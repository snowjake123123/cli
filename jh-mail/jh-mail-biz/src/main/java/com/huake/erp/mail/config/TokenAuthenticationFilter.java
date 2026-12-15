package com.huake.erp.mail.config;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.SecureUtil;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.config.agent.AgentRequestPathMatcher;
import com.huake.erp.common.config.agent.AgentRequestWrapper;
import com.huake.erp.common.config.agent.AgentVersionUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.HuakeTokenUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.error.AuthErrorCode;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.api.feign.RemoteAgentSecurityService;
import com.huake.erp.security.api.feign.RemoteSecurityUserInfoService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAuthReqDto;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.annotation.Resource;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token认证过滤器
 * 从网关透传的Token中获取用户信息，并调用用户服务获取完整用户信息
 *
 * <p>/agent/** 只接受 AI Agent 令牌（X-API-Key + X-Jiufire-Org-Id），经 Feign 回主服务校验，不接受登录 Token。</p>
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@Slf4j
@Component
public class TokenAuthenticationFilter extends OncePerRequestFilter {

    /** HTTP 400 */
    private static final int HTTP_BAD_REQUEST = 400;

    /** HTTP 401 */
    private static final int HTTP_UNAUTHORIZED = 401;

    /** HTTP 403 */
    private static final int HTTP_FORBIDDEN = 403;

    /** HTTP 426 */
    private static final int HTTP_UPGRADE_REQUIRED = 426;

    /** HTTP 429 */
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    /** 并发超限时建议等待秒数 */
    private static final int BUSY_RETRY_AFTER_SECONDS = 2;

    /** 认证结果缓存：键为 令牌 SHA-256 + 组织 ID，只缓存成功结果 */
    private final Map<String, CachedAuth> agentAuthCache = new ConcurrentHashMap<>();

    @Resource
    private RemoteSecurityUserInfoService remoteSecurityUserInfoService;

    @Resource
    private RemoteAgentSecurityService remoteAgentSecurityService;

    @Resource
    private AgentRateLimiter agentRateLimiter;

    /** AI Agent CLI 最低支持版本 */
    @Value("${agent.cli.min-version:}")
    private String agentCliMinVersion;

    /** Agent 认证结果缓存秒数（令牌吊销、权限变更最多延迟该时长生效）；0 表示不缓存 */
    @Value("${agent.auth-cache.seconds:30}")
    private long agentAuthCacheSeconds;

    /** Agent 认证结果缓存条数上限 */
    @Value("${agent.auth-cache.max-entries:5000}")
    private int agentAuthCacheMaxEntries;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // AI Agent 通道单独认证，不走登录 Token
        if (AgentRequestPathMatcher.matches(request)) {
            doAgentFilter(request, response, filterChain);
            return;
        }

        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                log.debug("邮件微服务认证成功~~~，用户ID: {}, 用户名: {}", authentication.getPrincipal(), authentication.getName());
                filterChain.doFilter(request, response);
                return;
            }

            // 获取Token
            String token = getTokenFromRequest(request);

            if (CharSequenceUtil.isNotBlank(token)) {
                // 通过Token直接获取用户信息
                BaseResult<SecurityUserInfo> userInfoBaseResult = getUserInfoByToken(token);

                if (userInfoBaseResult != null && userInfoBaseResult.isSuccess()) {
                    // 设置到SecurityContext中
                    SecurityUserInfo userInfo = userInfoBaseResult.getData();
                    setSecurityContext(userInfo);
                    log.debug("邮件微服务认证成功，用户ID: {}, 用户名: {}", userInfo.getUserId(), userInfo.getUsername());
                } else {
                    if (userInfoBaseResult == null) {
                        userInfoBaseResult = BaseResult.ofFail(AuthErrorCode.CERTIFICATE_EXPIRE);
                    }
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write(userInfoBaseResult.toString());
                    response.getWriter().flush();
                    response.getWriter().close();
                    return;
                }
            }
        } catch (Exception e) {
            log.warn("Token认证失败", e);
            throw e;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求中获取Token，允许认证失败
     * 优先从网关传递的X-Token头获取，其次从Authorization头获取
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        try {
            // 优先从网关传递的X-Token头获取
            String token = request.getHeader("X-Token");
            if (CharSequenceUtil.isNotBlank(token)) {
                return token;
            }

            // 其次从Authorization头获取
            return HuakeTokenUtil.getToken(request);
        } catch (Exception e) {
            log.debug("获取Token失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 通过Token获取用户信息
     */
    private BaseResult<SecurityUserInfo> getUserInfoByToken(String token) {
        try {
            // 移除Bearer前缀（如果存在）
            if (!token.startsWith(SecurityCons.TOKEN_PREFIX)) {
                token = SecurityCons.TOKEN_PREFIX + token;
            }
            return remoteSecurityUserInfoService.getSecurityUserByToken(token);
        } catch (Exception e) {
            log.error("调用用户服务获取用户信息失败", e);
        }
        return null;
    }

    /**
     * 设置用户信息到SecurityContext
     */
    private void setSecurityContext(SecurityUserInfo userInfo) {
        UsernamePasswordAuthenticationToken authenticationToken =
                UsernamePasswordAuthenticationToken.authenticated(
                        userInfo,
                        userInfo.getPassword(),
                        userInfo.getAuthorities()
                );
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
    }

    /**
     * AI Agent 令牌认证：经 Feign 回主服务完成令牌、组织、三级授权校验（结果短缓存），账号级限流在本服务计数
     */
    private void doAgentFilter(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        AgentRequestWrapper wrapper = new AgentRequestWrapper(request);
        // 数据权限页面只能由服务端按接口注解决定，客户端自带的 MenuKey 不生效
        wrapper.removeHeader(CommonConstants.MENU_KEY);
        response.setHeader(AgentCons.TRACE_ID_HEADER, AgentRequestContext.traceId(wrapper));
        if (AgentVersionUtil.isLower(wrapper.getHeader(AgentCons.CLI_VERSION_HEADER), agentCliMinVersion)) {
            writeAgentError(response, HTTP_UPGRADE_REQUIRED,
                    BaseResult.ofFailWithArgs(AgentErrorCode.CLI_VERSION_TOO_LOW, agentCliMinVersion));
            return;
        }
        String apiKey = wrapper.getHeader(AgentCons.API_KEY_HEADER);
        if (CharSequenceUtil.isBlank(apiKey)) {
            writeAgentError(response, HTTP_UNAUTHORIZED, BaseResult.ofFail(AgentErrorCode.TOKEN_INVALID));
            return;
        }
        String orgHeader = wrapper.getHeader(AgentCons.ORG_ID_HEADER);
        if (CharSequenceUtil.isBlank(orgHeader) || !CharSequenceUtil.isNumeric(orgHeader.trim())) {
            writeAgentError(response, HTTP_BAD_REQUEST, BaseResult.ofFail(AgentErrorCode.ORG_REQUIRED));
            return;
        }
        // 单实例并发上限：超出直接 429，不排队占用业务线程
        if (!agentRateLimiter.tryEnter()) {
            log.warn("Agent请求超出单实例并发上限: uri={}", wrapper.getRequestURI());
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(BUSY_RETRY_AFTER_SECONDS));
            writeAgentError(response, HTTP_TOO_MANY_REQUESTS, BaseResult.ofFail(AgentErrorCode.SERVER_BUSY));
            return;
        }
        try {
            AgentAuthReqDto reqDto = new AgentAuthReqDto();
            reqDto.setApiKey(apiKey.trim());
            reqDto.setOrgId(Long.valueOf(orgHeader.trim()));
            reqDto.setClientIp(AgentRequestContext.clientIp(wrapper));
            BaseResult<AgentAuthRespDto> auth;
            try {
                auth = authenticateAgent(reqDto);
            } catch (Exception e) {
                log.error("Agent令牌认证调用主服务失败: uri={}", wrapper.getRequestURI(), e);
                writeAgentError(response, HTTP_UNAUTHORIZED, BaseResult.ofFail(AgentErrorCode.TOKEN_INVALID));
                return;
            }
            if (auth == null || !auth.isSuccess() || auth.getData() == null || auth.getData().getUser() == null) {
                writeAgentError(response, agentHttpStatus(auth), auth == null ? BaseResult.ofFail(AgentErrorCode.TOKEN_INVALID) : auth);
                return;
            }
            // 账号级限流与主服务共用同一组 Redis 计数
            long retryAfter = agentRateLimiter.acquireAccount(auth.getData().getUser().getAccountId(),
                    AgentRateLimiter.weight(wrapper.getRequestURI()));
            if (retryAfter > 0) {
                response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter));
                writeAgentError(response, HTTP_TOO_MANY_REQUESTS, BaseResult.ofFail(AgentErrorCode.RATE_LIMITED));
                return;
            }
            doAgentAuthenticated(wrapper, response, filterChain, auth.getData());
        } finally {
            agentRateLimiter.leave();
        }
    }

    /**
     * 认证成功：写入安全上下文后继续过滤链，结束时清理线程上下文
     */
    private void doAgentAuthenticated(AgentRequestWrapper wrapper, HttpServletResponse response, FilterChain filterChain,
                                      AgentAuthRespDto auth) throws ServletException, IOException {
        try {
            SecurityUtil.setUser(auth.getUser());
            wrapper.setAttribute(AgentCons.ATTR_AUTHENTICATED, Boolean.TRUE);
            wrapper.setAttribute(AgentCons.ATTR_TOKEN_ID, auth.getTokenId());
            wrapper.setAttribute(AgentCons.ATTR_TOKEN_PREFIX, auth.getTokenPrefix());
            wrapper.setAttribute(AgentCons.ATTR_TOKEN_EXPIRE_AT, auth.getTokenExpireAt());
            AgentRequestContext.writeOrgHeaders(response, auth.getUser());
            filterChain.doFilter(wrapper, response);
        } finally {
            // 线程复用时防止串用用户上下文
            HuakeSecurityContextHolder.clearContext();
            SecurityContextHolder.clearContext();
        }
    }

    /**
     * 经主服务认证令牌；成功结果在本实例缓存，减少每次请求的远程调用
     */
    private BaseResult<AgentAuthRespDto> authenticateAgent(AgentAuthReqDto reqDto) {
        if (agentAuthCacheSeconds <= 0) {
            return remoteAgentSecurityService.authenticate(reqDto);
        }
        String key = SecureUtil.sha256(reqDto.getApiKey()) + ":" + reqDto.getOrgId();
        long now = System.currentTimeMillis();
        CachedAuth cached = agentAuthCache.get(key);
        if (cached != null && cached.expireAt > now) {
            return BaseResult.ofSuccess(cached.auth);
        }
        BaseResult<AgentAuthRespDto> auth = remoteAgentSecurityService.authenticate(reqDto);
        if (auth != null && auth.isSuccess() && auth.getData() != null && auth.getData().getUser() != null) {
            if (agentAuthCache.size() >= agentAuthCacheMaxEntries) {
                agentAuthCache.entrySet().removeIf(entry -> entry.getValue().expireAt <= now);
            }
            if (agentAuthCache.size() < agentAuthCacheMaxEntries) {
                agentAuthCache.put(key, new CachedAuth(auth.getData(), now + agentAuthCacheSeconds * 1000L));
            }
        } else {
            agentAuthCache.remove(key);
        }
        return auth;
    }

    /**
     * 认证结果缓存项
     */
    private static final class CachedAuth {

        private final AgentAuthRespDto auth;

        private final long expireAt;

        private CachedAuth(AgentAuthRespDto auth, long expireAt) {
            this.auth = auth;
            this.expireAt = expireAt;
        }
    }

    /**
     * 按错误码确定 HTTP 状态
     */
    private int agentHttpStatus(BaseResult<?> result) {
        if (result == null) {
            return HTTP_UNAUTHORIZED;
        }
        int code = result.getCode();
        if (code == AgentErrorCode.TOKEN_INVALID.getCode()) {
            return HTTP_UNAUTHORIZED;
        }
        if (code == AgentErrorCode.ORG_REQUIRED.getCode()) {
            return HTTP_BAD_REQUEST;
        }
        if (code == AgentErrorCode.RATE_LIMITED.getCode()) {
            return HTTP_TOO_MANY_REQUESTS;
        }
        return HTTP_FORBIDDEN;
    }

    /**
     * 输出 Agent 认证错误（文案由主服务按语言翻译后返回；本地错误使用默认文案）
     */
    private void writeAgentError(HttpServletResponse response, int status, BaseResult<?> result) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(result.toString());
        response.getWriter().flush();
    }
}
