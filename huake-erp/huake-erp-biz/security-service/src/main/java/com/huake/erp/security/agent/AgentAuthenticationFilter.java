package com.huake.erp.security.agent;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.config.agent.AgentRequestPathMatcher;
import com.huake.erp.common.config.agent.AgentRequestWrapper;
import com.huake.erp.common.config.agent.AgentVersionUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * AI Agent 令牌认证过滤器（Spring Security 过滤链，位于 LoginFilter 之前）
 *
 * <p>只处理 /agent/**：校验 X-API-Key + X-Jiufire-Org-Id，成功后写入安全上下文并标记已认证，
 * LoginFilter 见标记跳过 Bearer 校验；/agent/** 不接受登录态 Bearer。请求结束清理线程上下文。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
public class AgentAuthenticationFilter extends OncePerRequestFilter {

    /** HTTP 400 */
    private static final int HTTP_BAD_REQUEST = 400;

    /** HTTP 401 */
    private static final int HTTP_UNAUTHORIZED = 401;

    /** HTTP 429 */
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    /** 并发超限时建议等待秒数 */
    private static final int BUSY_RETRY_AFTER_SECONDS = 2;

    /** HTTP 426 */
    private static final int HTTP_UPGRADE_REQUIRED = 426;

    /** HTTP 500 */
    private static final int HTTP_SERVER_ERROR = 500;

    private final AgentTokenService tokenService;

    private final AgentRateLimiter rateLimiter;

    private final MessageSource messageSource;

    private final String minCliVersion;

    /**
     * 构造过滤器
     *
     * @param tokenService  令牌服务
     * @param rateLimiter   限流器
     * @param messageSource 国际化资源
     * @param minCliVersion 最低支持的 CLI 版本
     */
    public AgentAuthenticationFilter(AgentTokenService tokenService, AgentRateLimiter rateLimiter,
                                     MessageSource messageSource, String minCliVersion) {
        this.tokenService = tokenService;
        this.rateLimiter = rateLimiter;
        this.messageSource = messageSource;
        this.minCliVersion = minCliVersion;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!AgentRequestPathMatcher.matches(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        AgentRequestWrapper wrapper = new AgentRequestWrapper(request);
        // 数据权限页面只能由服务端按接口注解决定，客户端自带的 MenuKey 不生效
        wrapper.removeHeader(CommonConstants.MENU_KEY);
        response.setHeader(AgentCons.TRACE_ID_HEADER, AgentRequestContext.traceId(wrapper));

        if (!AgentRequestPathMatcher.isVersion(wrapper)
                && AgentVersionUtil.isLower(wrapper.getHeader(AgentCons.CLI_VERSION_HEADER), minCliVersion)) {
            writeError(response, HTTP_UPGRADE_REQUIRED, AgentErrorCode.CLI_VERSION_TOO_LOW, minCliVersion);
            return;
        }
        String apiKey = wrapper.getHeader(AgentCons.API_KEY_HEADER);
        if (CharSequenceUtil.isBlank(apiKey)) {
            writeError(response, HTTP_UNAUTHORIZED, AgentErrorCode.TOKEN_INVALID);
            return;
        }
        if (AgentRequestPathMatcher.isOrgList(wrapper)) {
            writeOrgs(response, apiKey.trim(), wrapper.getRequestURI());
            return;
        }
        Long orgId = parseOrgId(wrapper.getHeader(AgentCons.ORG_ID_HEADER));
        if (orgId == null) {
            writeError(response, HTTP_BAD_REQUEST, AgentErrorCode.ORG_REQUIRED);
            return;
        }

        // 单实例并发上限：超出直接 429，不排队占用业务线程
        if (!rateLimiter.tryEnter()) {
            log.warn("Agent请求超出单实例并发上限: uri={}", wrapper.getRequestURI());
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(BUSY_RETRY_AFTER_SECONDS));
            writeError(response, HTTP_TOO_MANY_REQUESTS, AgentErrorCode.SERVER_BUSY);
            return;
        }
        try {
            AgentAuthRespDto auth;
            try {
                auth = tokenService.authenticate(apiKey.trim(), orgId, AgentRequestContext.clientIp(wrapper),
                        AgentRateLimiter.weight(wrapper.getRequestURI()));
            } catch (AgentAccessException e) {
                log.warn("Agent认证拒绝: uri={}, code={}, message={}", wrapper.getRequestURI(), e.getErrorCode().getCode(), e.getMessage());
                if (e.getRetryAfterSeconds() > 0) {
                    response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()));
                }
                writeError(response, e.getHttpStatus(), e.getErrorCode(), e.getArgs());
                return;
            } catch (Exception e) {
                log.error("Agent认证异常: uri={}", wrapper.getRequestURI(), e);
                writeError(response, HTTP_SERVER_ERROR, AgentErrorCode.TOKEN_INVALID);
                return;
            }
            doAuthenticated(wrapper, response, filterChain, auth);
        } finally {
            rateLimiter.leave();
        }
    }

    /**
     * 认证成功：写入安全上下文后继续过滤链，结束时清理线程上下文
     */
    private void doAuthenticated(AgentRequestWrapper wrapper, HttpServletResponse response, FilterChain filterChain,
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
            // 线程复用时统一清理全部安全上下文（Spring Security / Huake / SimpleUser）
            SecurityUtil.clearUser();
        }
    }

    /**
     * 输出令牌账号可选的组织：令牌代表账号身份，组织由用户在使用时选择
     */
    private void writeOrgs(HttpServletResponse response, String apiKey, String uri) throws IOException {
        BaseResult<Object> result;
        try {
            result = BaseResult.ofSuccess(tokenService.listOrgs(apiKey));
        } catch (AgentAccessException e) {
            log.warn("Agent组织列表拒绝: uri={}, code={}", uri, e.getErrorCode().getCode());
            if (e.getRetryAfterSeconds() > 0) {
                response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()));
            }
            writeError(response, e.getHttpStatus(), e.getErrorCode(), e.getArgs());
            return;
        }
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(result.toString());
        response.getWriter().flush();
    }

    /**
     * 解析组织 ID
     */
    private Long parseOrgId(String value) {
        if (CharSequenceUtil.isBlank(value) || !CharSequenceUtil.isNumeric(value.trim())) {
            return null;
        }
        try {
            long orgId = Long.parseLong(value.trim());
            return orgId > 0 ? orgId : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 输出统一 JSON 错误（按请求语言翻译文案）
     */
    private void writeError(HttpServletResponse response, int status, ErrorCodeModel errorCode, Object... args)
            throws IOException {
        String message = translate(errorCode, args);
        BaseResult<Object> result = BaseResult.ofFail(errorCode.getCode(), message);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(result.toString());
        response.getWriter().flush();
    }

    /**
     * 翻译错误码文案；资源缺失时退回默认文案
     */
    private String translate(ErrorCodeModel errorCode, Object... args) {
        Locale locale = UserLocaleContextHolder.getLocale();
        String fallback = args == null || args.length == 0 ? errorCode.getMessage()
                : MessageFormat.format(errorCode.getMessage(), args);
        try {
            return messageSource.getMessage(String.valueOf(errorCode.getCode()), args, fallback, locale);
        } catch (Exception e) {
            return fallback;
        }
    }
}
