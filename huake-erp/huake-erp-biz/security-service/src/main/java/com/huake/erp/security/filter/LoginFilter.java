package com.huake.erp.security.filter;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.http.HttpStatus;
import com.huake.erp.common.config.agent.AgentRequestPathMatcher;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.common.tools.exception.MultipartTenantAccountException;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.common.tools.util.ResponseResult;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.core.BearerTokenAuthenticationProvider;
import com.huake.erp.security.core.JhAuthenticationManager;
import com.huake.erp.security.handler.AuthFailureHandler;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.property.HuakeRedisProperties;
import com.huake.erp.security.service.SecurityUserInfoService;
import com.huake.erp.security.service.TenantRemovalLoginGuard;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.MessageSource;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.server.resource.BearerTokenAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.common.tools.contants.SecCacheKey.ACCESS_TOKEN_RENEWAL;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCESS_USER;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_APP;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_TO_ACCESS_APP;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_TO_ACCESS_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.DUPLICATE_LOGIN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORG_BASE_CURRENCY_SWITCH_FROZEN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_TOKEN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_USER;
import static com.huake.erp.model.base.constants.SecurityCons.AUTHORIZATION;
import static com.huake.erp.model.base.constants.SecurityCons.DEFAULT_ANT_PATH_REQUEST_MATCHER;
import static com.huake.erp.model.base.constants.SecurityCons.MESSAGE_POLLING_REQUEST_MATCHER;
import static com.huake.erp.model.base.constants.SecurityCons.TOKEN_PREFIX;
import static com.huake.erp.model.base.msg.AuthErrorCode.ACCOUNT_DUPLICATE_LOGIN;
import static com.huake.erp.model.base.msg.AuthErrorCode.CERTIFICATE_EXPIRE;
import static com.huake.erp.model.base.msg.AuthErrorCode.CERTIFICATE_INVALID;
import static com.huake.erp.model.base.msg.AuthErrorCode.USER_LOGOUT;

/**
 * 用户登录Filter
 *
 * @author Liuzy
 * @since 2023-06-25
 */
@Slf4j
public class LoginFilter extends OncePerRequestFilter {

    /**
     * Redis TTL 返回 -2 表示键不存在
     */
    private static final long KEY_ABSENT_TTL = -2L;


    /** 久火云印代用户调 ERP 的接口路径（含网关前缀时也能匹配） */
    private static final String QL_PRINT_CALLBACK = "/biz/print-v2/qp/";

    private final AuthFailureHandler failureHandler;
    private final HuakeRedisProperties property;
    private final SecurityUserInfoService userInfoService;
    private final I18nConverter converter;
    private final MessageSource messageSource;
    private final TenantRemovalLoginGuard tenantRemovalLoginGuard;

    public LoginFilter(AuthFailureHandler authFailureHandler) {
        this.failureHandler = authFailureHandler;
        this.messageSource = SpringUtil.getBean("messageSource");
        this.property = SpringUtil.getBean("huakeRedisProperties");
        this.userInfoService = SpringUtil.getBean("securityUserInfoService");
        this.converter = SpringUtil.getBean("i18nConverter");
        this.tenantRemovalLoginGuard = SpringUtil.getBean(TenantRemovalLoginGuard.class);
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request,
                                    @NotNull HttpServletResponse response,
                                    @NotNull FilterChain filterChain) throws ServletException, IOException {

        // 判断是否为/login登录请求
        if (DEFAULT_ANT_PATH_REQUEST_MATCHER.matches(request)) {
            String username = request.getParameter("username");
            String password = request.getParameter("password");
            String userId = request.getParameter("userId");
            // 只有userId为空时，才需要校验用户名密码 userId不为空场景1、切换用户 2、切换组织
            if (CharSequenceUtil.isBlank(userId) && (CharSequenceUtil.isBlank(username) || CharSequenceUtil.isBlank(password))) {
                response.getWriter().write(
                        ResponseResult.<String>fail("The username or password cannot be empty",
                                HttpStatus.HTTP_PRECON_FAILED).toString());
                response.getWriter().flush();
                response.getWriter().close();
                return;
            }

            filterChain.doFilter(request, response);
        } else {
            String rpcRequest = request.getHeader(SecurityCons.FEIGN_REQUEST);
            if (Objects.equals(SecurityCons.FEIGN_REQUEST_VALUE, rpcRequest)) {
                filterChain.doFilter(request, response);
                return;
            }
            // Agent 令牌已认证的请求跳过Bearer Token验证(由AgentAuthenticationFilter处理)
            if (Boolean.TRUE.equals(request.getAttribute(AgentCons.ATTR_AUTHENTICATED))) {
                filterChain.doFilter(request, response);
                return;
            }
            // /agent/** 仅支持 API 令牌鉴权，不接受登录态 Bearer Token
            if (AgentRequestPathMatcher.matches(request)) {
                response.setStatus(HttpStatus.HTTP_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(BaseResult.ofFail(AgentErrorCode.TOKEN_INVALID).toString());
                response.getWriter().flush();
                return;
            }
            String auth = request.getHeader(AUTHORIZATION);
            BearerTokenException headerError = null;
            if (CharSequenceUtil.isBlank(auth)) {
                headerError = new BearerTokenException(AuthErrorCode.AUTHENTICATION_HEADER.getMessage(), CERTIFICATE_EXPIRE.getCode());
            } else if (!auth.startsWith(TOKEN_PREFIX)) {
                headerError = new BearerTokenException(AuthErrorCode.HEADER_BEARER.getMessage(), CERTIFICATE_INVALID.getCode());
            }
            if (headerError != null) {
                // 久火云印的接口直接回 401（抛出去会变成 500）；其他接口保持原样
                if (request.getRequestURI().contains(QL_PRINT_CALLBACK)) {
                    markQlPrintUnauthorized(request, response);
                    failureHandler.onAuthenticationFailure(request, response, headerError);
                    return;
                }
                throw headerError;
            }
            reviewFilterInternal(request, response, filterChain);
        }
    }

    public void reviewFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws IOException {

        boolean authenticated = false;
        try {
            String accessToken = request.getHeader(AUTHORIZATION).replace(TOKEN_PREFIX, "");
            // 统一检查会话与失效原因，避免并发删除缓存后误报普通过期；不通过时久火云印回调需返回 HTTP 401
            markQlPrintUnauthorized(request, response);
            if (!checkLoginInfo(accessToken, request, response)) {
                return;
            }
            if (!response.isCommitted() && request.getRequestURI().contains(QL_PRINT_CALLBACK)) {
                response.setStatus(HttpStatus.HTTP_OK);
            }
            BearerTokenAuthenticationToken authenticate = new BearerTokenAuthenticationToken(accessToken);
            List<AuthenticationProvider> providers = new ArrayList<>();
            providers.add(new BearerTokenAuthenticationProvider());
            JhAuthenticationManager authenticationManager = new JhAuthenticationManager(providers);
            Authentication authentication = authenticationManager.authenticate(authenticate);
            var securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);
            SecurityUserInfo securityUserInfo = (SecurityUserInfo) authentication.getPrincipal();
            tenantRemovalLoginGuard.check(securityUserInfo.getTenantId());
            // 非消息轮询接口时，token自动续期
            if (!MESSAGE_POLLING_REQUEST_MATCHER.matches(request)) {
                renewalToken(accessToken, securityUserInfo, request);
            }
            if (Objects.nonNull(securityUserInfo)
                    && (Objects.isNull(securityUserInfo.getOriginalUser())
                    || Objects.equals(securityUserInfo.getOriginalUser().getUserId(), securityUserInfo.getUserId()))) {
                // 判断当前用户是否为检查登录状态（切换账号状态），切换账号状态不做权限刷新
                String key = SecCacheKey.REFRESH_AUTH + securityUserInfo.getUserId();
                Object isRefresh = RedisUtil.strGet(key);
                if (isRefresh != null && Objects.equals(isRefresh, 1)) {
                    // 用户资料/角色权限变更后，同步刷新当前会话及另一端在线会话，并刷新本请求的 SecurityContext
                    RefreshResult refreshResult = reSetAuthWithStatus(securityUserInfo, accessToken);
                    if (refreshResult.user() != null) {
                        var refreshed = refreshResult.user();
                        var refreshedAuth = org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                                .authenticated(refreshed, refreshed.getPassword(), refreshed.getAuthorities());
                        var refreshedCtx = SecurityContextHolder.createEmptyContext();
                        refreshedCtx.setAuthentication(refreshedAuth);
                        SecurityContextHolder.setContext(refreshedCtx);
                        request.setAttribute("CURRENT_REQUEST_USER", refreshed);
                        if (SimpleUserContextHolder.getContext() != null) {
                            SimpleUserContextHolder.setContext(SimpleUserInfo.from(refreshed));
                        }
                        // 仅在当前与另一端在线会话均刷新成功时删除刷新提醒
                        if (refreshResult.allSessionsRefreshed()) {
                            RedisUtil.delete(key);
                        }
                    }
                }
            }
            authenticated = true;
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error("LoginFilter reviewFilterInternal error: ", e);
            if (response.isCommitted()) {
                return;
            }
            if (!authenticated) {
                markQlPrintUnauthorized(request, response);
            }
            try {
                handlerI18nMsg(e, request, response);
            } catch (Exception ex) {
                // 兜底：如果Writer获取失败（已被占用），尝试用OutputStream输出
                if (!response.isCommitted()) {
                    ServletOutputStream outputStream = response.getOutputStream();
                    outputStream.write(ResponseResult.fail(e.getMessage(), HttpStatus.HTTP_INTERNAL_ERROR).toString().getBytes(StandardCharsets.UTF_8));
                    outputStream.flush();
                    outputStream.close();
                }
                log.error("LoginFilter write response error: ", ex);
            }
        }
    }

    private record RefreshResult(SecurityUserInfo user, boolean allSessionsRefreshed) {
    }

    /**
     * 久火云印（ql-print）代用户调 ERP 的接口（/biz/print-v2/qp/**）：协议约定登录失效时返回 HTTP 401（REV-0005 P1-1），
     * 响应体格式不变；其他接口保持原来的 HTTP 200 + 错误码。在写失败响应之前调用。
     *
     * @param request  请求
     * @param response 响应
     */
    private static void markQlPrintUnauthorized(HttpServletRequest request, HttpServletResponse response) {
        if (!response.isCommitted() && request.getRequestURI().contains(QL_PRINT_CALLBACK)) {
            response.setStatus(HttpStatus.HTTP_UNAUTHORIZED);
        }
    }

    /**
     * 当更新用户角色权限相关时候调用重新设置用户角色权限，并同步刷新该用户在另一端（PC/APP）的在线会话。
     */
    public SecurityUserInfo reSetAuth(SecurityUserInfo securityUserInfo, String accessToken) {
        return reSetAuthWithStatus(securityUserInfo, accessToken).user();
    }

    private RefreshResult reSetAuthWithStatus(SecurityUserInfo securityUserInfo, String accessToken) {
        try {
            SecurityUserInfo newUser = buildRefreshedUser(securityUserInfo, accessToken);
            writeSessionPreservingTtl(SecCacheKey.ACCESS_USER + accessToken,
                    SecCacheKey.SIMPLE_USER + accessToken, newUser, false);
            boolean pcOk = refreshSiblingSession(securityUserInfo.getUserId(), accessToken, ACCOUNT_TO_ACCESS_PC);
            boolean appOk = refreshSiblingSession(securityUserInfo.getUserId(), accessToken, ACCOUNT_TO_ACCESS_APP);
            return new RefreshResult(newUser, pcOk && appOk);
        } catch (Exception ex) {
            log.error("login-清理用户权限失败", ex);
            return new RefreshResult(null, false);
        }
    }

    private SecurityUserInfo buildRefreshedUser(SecurityUserInfo existing, String token) {
        SecurityUserInfo newUser = userInfoService.findUserByUserId(existing.getUserId(), existing.getClientType());
        if (Objects.nonNull(existing.getOriginalUser())
                && !Objects.equals(existing.getOriginalUser().getUserId(), existing.getUserId())) {
            newUser.setOriginalUser(existing.getOriginalUser());
        } else {
            SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(newUser, SecurityUserInfo.class);
            newUser.setOriginalUser(originalUserInfo);
        }
        newUser.setAccessToken(token);
        // 权限刷新不等于重新登录，必须保留原会话版本。
        newUser.setBaseCurrencySessionVersion(existing.getBaseCurrencySessionVersion());
        return newUser;
    }

    private boolean refreshSiblingSession(Long userId, String currentToken, String keyPrefix) {
        try {
            Object objToken = RedisUtil.strGet(keyPrefix + userId);
            if (Objects.isNull(objToken)) {
                return true;
            }
            Object raw = objToken instanceof String ? objToken : BeanUtil.beanToMap(objToken, "token").get("token");
            String siblingToken = raw == null ? null : String.valueOf(raw);
            if (CharSequenceUtil.isBlank(siblingToken) || Objects.equals(siblingToken, currentToken)) {
                return true;
            }
            String accessKey = SecCacheKey.ACCESS_USER + siblingToken;
            SecurityUserInfo siblingUser = RedisUtil.strGet(accessKey);
            if (siblingUser == null || !Objects.equals(siblingUser.getUserId(), userId)) {
                return true;
            }
            SecurityUserInfo refreshedSibling = buildRefreshedUser(siblingUser, siblingToken);
            // 仅当会话键仍存在时按原剩余 TTL 回写，防止重建已注销或过期的会话
            writeSessionPreservingTtl(accessKey, SecCacheKey.SIMPLE_USER + siblingToken, refreshedSibling, true);
            return true;
        } catch (Exception ex) {
            log.warn("刷新另一端在线会话权限失败 userId={}", userId, ex);
            return false;
        }
    }

    private void writeSessionPreservingTtl(String accessKey, String simpleKey, SecurityUserInfo user, boolean requirePresent) {
        Long ttl = RedisUtil.getKeyTtl(accessKey);
        boolean skipWrite = requirePresent && (ttl == null || ttl == KEY_ABSENT_TTL);
        if (skipWrite) {
            return;
        }
        SimpleUserInfo simple = SimpleUserInfo.from(user);
        if (ttl != null && ttl > 0L) {
            RedisUtil.strSet(accessKey, user, ttl);
            RedisUtil.strSet(simpleKey, simple, ttl);
        } else {
            RedisUtil.strSet(accessKey, user);
            RedisUtil.strSet(simpleKey, simple);
        }
    }


    /**
     * 检查重复登录
     *
     * @param accessToken 当前登录用户的访问令牌
     * @param request     当前请求对象
     * @param response    当前响应对象
     * @return 是否为重复登录状态 true：未重复登录 false：重复登录
     * @throws IOException IO异常
     */
    public boolean checkLoginInfo(String accessToken, HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 获取当前登录用户
        SecurityUserInfo securityUserInfo = RedisUtil.strGet(ACCESS_USER + accessToken);
        if (securityUserInfo == null) {
            ErrorCodeModel error = RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_SESSION_REVOKED + accessToken)
                    ? AdminErrorCode.ORG_BASE_CURRENCY_SESSION_EXPIRED : CERTIFICATE_EXPIRE;
            failureHandler.onAuthenticationFailure(request, response,
                    new BearerTokenException(error.getMessage(), error.getCode()));
            return false;
        }
        //判断当前用户登录信息是否更改
        boolean isLogout = false;
        String msg = "";
        String userLogoutKey = CharSequenceUtil.equals(ClientTypeUtil.getClientType(request), ClientTypeEnum.mobile.name())
                ? ACCOUNT_LOGOUT_APP : ACCOUNT_LOGOUT_PC;
        if (Objects.nonNull(securityUserInfo)
                && Objects.nonNull(securityUserInfo.getOriginalUser())) {
            Long currentAccountId = securityUserInfo.getAccountId();
            if (!Objects.equals(securityUserInfo.getOriginalUser().getAccountId(), currentAccountId)) {
                userLogoutKey = userLogoutKey + securityUserInfo.getOriginalUser().getUserId();
            } else {
                userLogoutKey = userLogoutKey + securityUserInfo.getUserId();
            }
            if (Boolean.TRUE.equals(RedisUtil.strExistKey(userLogoutKey))) {
                isLogout = true;
                msg = getLogoutMessage(userLogoutKey, request);
                RedisUtil.delete(userLogoutKey);
                log.info("删除redis user 数据：{}", userLogoutKey);
            }
        }
        if (isLogout) {
            BearerTokenException ex = new BearerTokenException(msg, USER_LOGOUT.getCode());
            failureHandler.onAuthenticationFailure(request, response, ex);
            return false;
        }
        // 先失效旧会话，退出原因保留至原会话过期，供并发及后续请求一致识别。
        if (Objects.nonNull(securityUserInfo) && Objects.nonNull(securityUserInfo.getOrgId())) {
            String version = RedisUtil.strGet(SecCacheKey.ORG_BASE_CURRENCY_SESSION_VERSION
                    + securityUserInfo.getTenantId() + ":" + securityUserInfo.getOrgId());
            if (!Objects.equals(version, securityUserInfo.getBaseCurrencySessionVersion())) {
                Long ttl = RedisUtil.getKeyTtl(ACCESS_USER + accessToken);
                RedisUtil.strSet(SecCacheKey.ORG_BASE_CURRENCY_SESSION_REVOKED + accessToken, 1,
                        ttl != null && ttl > 0 ? ttl : 300L);
                RedisUtil.strDelByKeys(ACCESS_USER + accessToken, SecCacheKey.SIMPLE_USER + accessToken);
                BearerTokenException ex = new BearerTokenException(
                        AdminErrorCode.ORG_BASE_CURRENCY_SESSION_EXPIRED.getMessage(),
                        AdminErrorCode.ORG_BASE_CURRENCY_SESSION_EXPIRED.getCode());
                failureHandler.onAuthenticationFailure(request, response, ex);
                return false;
            }
        }
        if (Objects.nonNull(securityUserInfo) && Objects.nonNull(securityUserInfo.getOrgId())
                && RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + securityUserInfo.getOrgId())) {
            BearerTokenException ex = new BearerTokenException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getMessage(),
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getCode());
            failureHandler.onAuthenticationFailure(request, response, ex);
            return false;
        }
        // GGXM-2285：组织本位币切换冻结窗口封窗——该组织全部会话（含读请求）一律拒绝，
        // 切换完成自动恢复；Feign 内部链路与 API-KEY 请求在 doFilterInternal 已提前放行不受影响
        if (Objects.nonNull(securityUserInfo) && Objects.nonNull(securityUserInfo.getOrgId())
                && RedisUtil.strExistKey(ORG_BASE_CURRENCY_SWITCH_FROZEN + securityUserInfo.getOrgId())) {
            BearerTokenException ex = new BearerTokenException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN.getMessage(),
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN.getCode());
            failureHandler.onAuthenticationFailure(request, response, ex);
            return false;
        }
        // 是否开启重复登录强制下线，未开启则返回true,即非重复登录
        if (Boolean.FALSE.equals(property.getIsOpenDuplicateLoginWarning())) {
            return true;
        }
        // 判断当前用户是否为检查登录状态（切换账号状态）
        if (Objects.nonNull(securityUserInfo)
                && Objects.nonNull(securityUserInfo.getOriginalUser())
                && !Objects.equals(securityUserInfo.getOriginalUser().getAccountId(), securityUserInfo.getAccountId())) {
            // 获取原始用户的访问令牌
            Long originalUserId = securityUserInfo.getOriginalUser().getUserId();
            String originalUserIdToAccessKey = SecCacheKey.ORIGINAL_ACCESS_USER + originalUserId;
            String originalAccessToken = RedisUtil.strGet(originalUserIdToAccessKey);
            // 如果是切换账号的场景,不做重复登录检查,直接返回true
            return true;
        }
        // 非检查登录状态下，检查当前用户是否被重复登录true：未重复登录 false：重复登录
        return !isDuplicateLogin(accessToken, securityUserInfo.getUserId(), request, response);
    }

    /**
     * 判断是否重复登录
     *
     * @param accessToken 访问令牌
     * @param userId      用户ID
     * @param request     HTTP请求对象
     * @param response    HTTP响应对象
     * @return 是否重复登录 true不重复 false重复
     * @throws IOException IO异常
     */
    public boolean isDuplicateLogin(String accessToken, Long userId, HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 获取当前登录的客户端类型
        String clientType = ClientTypeUtil.getClientType(request);

        // 获取当前token对应的登录标记
        String loginFlag = RedisUtil.hashGet(DUPLICATE_LOGIN + userId, accessToken);

        // 若当前登录标志还存在且与当前客户端类型匹配,说明当前登录没有被挤掉
        if (CharSequenceUtil.isNotBlank(loginFlag) && loginFlag.equals(clientType)) {
            return false;
        }

        // 若当前登录标志不存在,说明当前登录已经被挤掉,强制下线
        String accessToUserDetailKey = ACCESS_USER + accessToken;
        RedisUtil.strDelByKeys(accessToUserDetailKey);
        BearerTokenException ex = new BearerTokenException("Duplicate login to the account.", ACCOUNT_DUPLICATE_LOGIN.getCode());
        failureHandler.onAuthenticationFailure(request, response, ex);
        return true;
    }

    /**
     * token续期
     *
     * @param accessToken      token值
     * @param securityUserInfo 用户信息
     */
    private void renewalToken(String accessToken, SecurityUserInfo securityUserInfo, HttpServletRequest request) {
        //设置过期时间
        if (RedisUtil.strExistKey(ACCESS_TOKEN_RENEWAL + accessToken)) {
            return;
        }
        // 设置token续期过期时间 5分钟
        Long timeToLive = property.getAccessTokenTimeToLive();
        RedisUtil.strSet(ACCESS_TOKEN_RENEWAL + accessToken, 1, 300);
        RedisUtil.setExpireByKey(ACCESS_USER + accessToken, timeToLive);
        RedisUtil.setExpireByKey(SecCacheKey.SIMPLE_USER + accessToken, timeToLive);
        String userIdToAccess = CharSequenceUtil.equals(ClientTypeUtil.getClientType(request),
                ClientTypeEnum.mobile.name()) ? ACCOUNT_TO_ACCESS_APP : ACCOUNT_TO_ACCESS_PC;

        Long currentUserId = securityUserInfo.getUserId();
        //若双id的key存在则说明是检查登录，需要对检查登录的用户信息续期
        if (Boolean.TRUE.equals(RedisUtil.strExistKey(ORIGINAL_ACCESS_TOKEN + accessToken))) {
            RedisUtil.setExpireByKey(ORIGINAL_ACCESS_TOKEN + accessToken, timeToLive);
            SecurityUserInfo originalUser = securityUserInfo.getOriginalUser();
            if (Objects.nonNull(originalUser) && Objects.nonNull(originalUser.getAccountId())) {
                Long originalAccountId = originalUser.getAccountId();
                Long originalUserId = originalUser.getUserId();
                RedisUtil.setExpireByKey(userIdToAccess + currentUserId + originalAccountId, timeToLive);
                String originalUserTokenKey = ORIGINAL_ACCESS_USER + originalUserId;
                RedisUtil.setExpireByKey(originalUserTokenKey, timeToLive);
                RedisUtil.setExpireByKey(DUPLICATE_LOGIN + RedisUtil.strGet(originalUserTokenKey), property.getDuplicateLoginWarningTimeToLive());
            }
        } else {
            RedisUtil.setExpireByKey(userIdToAccess + currentUserId, timeToLive);
            RedisUtil.setExpireByKey(DUPLICATE_LOGIN + currentUserId, property.getDuplicateLoginWarningTimeToLive());
        }
    }

    /**
     * 获取退出消息
     *
     * @param userLogoutKey 退出key
     * @param request       请求信息
     * @return 退出消息
     */
    private String getLogoutMessage(String userLogoutKey, HttpServletRequest request) {
        Map<String, String> langMessageMap = RedisUtil.hashGet(userLogoutKey);
        String headerLang = request.getHeader(CommonConstants.X_LANGUAGE);
        if (langMessageMap.containsKey(headerLang)) {
            return langMessageMap.get(headerLang);
        }
        for (Map.Entry<String, String> entry : langMessageMap.entrySet()) {
            return entry.getValue();
        }
        return converter.convertConstant(UserErrorCode.USER_CHANGE_PWD.getCode(), Locale.forLanguageTag(headerLang));
    }

    /**
     * 获取异常消息
     *
     * @param exception 错误信息
     * @param request   请求信息
     * @param response  响应信息
     * @return 错误信息
     */
    private void handlerI18nMsg(Exception exception, HttpServletRequest request, HttpServletResponse response) throws IOException {
        String errorMessage;
        int errorCode;
        // 是否租户管理员登录
        String tenantLogin = request.getParameter("tenantLogin");
        String[] args = null;
        if (exception instanceof UsernameNotFoundException) {
            if (CharSequenceUtil.isNotBlank(tenantLogin)) {
                errorMessage = AuthErrorCode.TENANT_ACCOUNT_NOT_EXIST.getMessage();
                errorCode = AuthErrorCode.TENANT_ACCOUNT_NOT_EXIST.getCode();
            } else {
                errorMessage = AuthErrorCode.USER_NOT_EXIST.getMessage();
                errorCode = AuthErrorCode.USER_NOT_EXIST.getCode();
            }
        } else if (exception instanceof AccountException accountException) {
            errorMessage = accountException.getMessage();
            errorCode = accountException.getCode();
            args = accountException.getParams();
        } else if (exception instanceof BadCredentialsException) {
            errorMessage = AuthErrorCode.PWD_ERROR.getMessage();
            errorCode = AuthErrorCode.PWD_ERROR.getCode();
        } else if (exception instanceof BearerTokenException bearerTokenException) {
            errorMessage = bearerTokenException.getMessage();
            errorCode = bearerTokenException.getCode();
        } else if (exception instanceof MultipartTenantAccountException e) {
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(ResponseResult.ok(e.getUserInfo().getTenantOrgVos()).toString());
            response.getWriter().flush();
            response.getWriter().close();
            return;
        } else {
            errorMessage = AuthErrorCode.CONCAT_ADMIN.getMessage();
            errorCode = AuthErrorCode.CONCAT_ADMIN.getCode();
        }
        log.info("login failure reason:{}, uri:{}, username: {}", errorMessage, request.getRequestURI(), request.getParameter("username"));
        response.setContentType("application/json;charset=UTF-8");
        String headerLang = request.getHeader(CommonConstants.X_LANGUAGE);
        String message = messageSource.getMessage(String.valueOf(errorCode), args, UserLocaleContextHolder.getLocale());
        if (headerLang != null) {
            message = messageSource.getMessage(String.valueOf(errorCode), args, Locale.forLanguageTag(headerLang));
        }
        response.getWriter().write(BaseResult.ofFail(errorCode, message).toString());
        response.getWriter().flush();
        response.getWriter().close();
    }

}
