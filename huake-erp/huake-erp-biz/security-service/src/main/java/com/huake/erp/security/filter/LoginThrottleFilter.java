package com.huake.erp.security.filter;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.service.LoginAttemptService;
import com.huake.erp.security.service.LoginCaptchaService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.MessageSource;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;

/**
 * 登录前置拦截过滤器（安全报告 P0-4 后续加固，方案二 + 方案三）。
 *
 * <p>位于 {@link LoginFilter} 之前，在密码校验发生前做两道检查：</p>
 * <ol>
 *   <li><b>锁定期检查</b>：账号处于阶梯锁定期内，直接返回 {@code 10024} 与剩余秒数，
 *       请求不再进入认证流程（即使密码正确）。<b>对一切登录认证尝试生效</b>——
 *       含切换组织/切换用户（userId 非空）的重新认证，避免"计数无条件、拦截有条件"
 *       的不对称漏洞；</li>
 *   <li><b>人机验证检查</b>：仅首次登录（userId 为空）时，账号累计失败次数达到阈值
 *       （默认 3 次）必须携带有效的 {@code captchaId + captchaCode} 参数，验证不通过
 *       返回 {@code 10025}（缺失或错误均为同一码，不向攻击者泄露"验证码错了还是没带"）。</li>
 * </ol>
 *
 * <p>注意：本过滤器<b>不做任何失败计数</b>——失败计数只发生在认证环节
 * （{@code AuthFailureHandler}，密码错误/账号不存在），验证码错误不计数，
 * 防止攻击者刷验证码堆高计数实施账号 DoS。</p>
 *
 * <p>验证码图片获取：{@code GET /login/captcha}（免鉴权，见 {@code LoginCaptchaController}）。</p>
 *
 * @author workbuddy
 * @since 2026-11-04
 */
@Slf4j
public class LoginThrottleFilter extends OncePerRequestFilter {

    private final LoginAttemptService attemptService;

    private final LoginCaptchaService captchaService;

    private final MessageSource messageSource;

    public LoginThrottleFilter(LoginAttemptService attemptService,
                               LoginCaptchaService captchaService,
                               MessageSource messageSource) {
        this.attemptService = attemptService;
        this.captchaService = captchaService;
        this.messageSource = messageSource;
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request,
                                    @NotNull HttpServletResponse response,
                                    @NotNull FilterChain filterChain) throws ServletException, IOException {
        // 兼容网关 StripPrefix 前后两种形态；直接比较请求 URI 与方法，
        // 不依赖 AntPathRequestMatcher 的 servletPath 语义（避免容器差异导致匹配失效）
        boolean loginPost = "POST".equalsIgnoreCase(request.getMethod())
                && (SecurityCons.DEFAULT_ANT_PATH_REQUEST_MATCHER.matches(request)
                    || "/login".equals(request.getRequestURI()));
        if (!loginPost) {
            filterChain.doFilter(request, response);
            return;
        }
        String username = request.getParameter("username");
        String userId = request.getParameter("userId");
        if (CharSequenceUtil.isBlank(username)) {
            // 参数缺失交给 LoginFilter 兜底，不做锁定/验证码判定
            log.info("登录前置拦截放行(参数缺失): uri={}, userIdPresent={}",
                    request.getRequestURI(), CharSequenceUtil.isNotBlank(userId));
            filterChain.doFilter(request, response);
            return;
        }
        boolean switchLogin = CharSequenceUtil.isNotBlank(userId);

        String headerLang = request.getHeader(CommonConstants.X_LANGUAGE);
        try {
            // 1. 锁定期检查：对一切登录认证尝试生效（含切换组织/切换用户的重新认证），期间密码正确也拒绝
            long lockedSeconds = attemptService.lockedSeconds(username);
            if (lockedSeconds > 0) {
                log.info("登录请求命中账号锁定期: 剩余={}s, uri={}, switchLogin={}",
                        lockedSeconds, request.getRequestURI(), switchLogin);
                writeJson(response, AuthErrorCode.LOGIN_ACCOUNT_LOCKED, new Object[]{lockedSeconds}, headerLang);
                return;
            }

            // 2. 人机验证检查：仅首次登录要求（切换组织/切换用户已有登录态，不强制验证码）；
            //    验证码错误不计失败次数，防止攻击者刷验证码堆高计数实施账号 DoS
            if (!switchLogin && attemptService.captchaRequired(username)) {
                String captchaId = request.getParameter("captchaId");
                String captchaCode = request.getParameter("captchaCode");
                if (CharSequenceUtil.isBlank(captchaId) || CharSequenceUtil.isBlank(captchaCode)) {
                    // 未携带验证码：引导前端拉图并展示输入框
                    log.info("登录请求未携带人机验证: uri={}", request.getRequestURI());
                    writeJson(response, AuthErrorCode.LOGIN_CAPTCHA_REQUIRED, null, headerLang);
                    return;
                }
                if (!captchaService.verify(captchaId, captchaCode)) {
                    // 携带但校验失败：明确告知"验证码错误"，前端据此刷新图片并清空输入
                    log.info("登录请求人机验证未通过: uri={}", request.getRequestURI());
                    writeJson(response, AuthErrorCode.LOGIN_CAPTCHA_ERROR, null, headerLang);
                    return;
                }
            }
        } catch (Exception e) {
            // 前置防护自身异常时不阻断登录主流程（内部服务已做 fail-open）
            log.error("登录前置拦截异常，放行: uri={}", request.getRequestURI(), e);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 输出与 AuthFailureHandler 一致的 BaseResult JSON 结构（HTTP 200 + 业务错误码）。
     * 语言优先级与 LoginFilter 一致：X-Language 头 > 用户 Locale 上下文。
     */
    private void writeJson(HttpServletResponse response, ErrorCodeModel errorCode, Object[] args,
                           String headerLang) throws IOException {
        String message = messageSource.getMessage(String.valueOf(errorCode.getCode()), args,
                UserLocaleContextHolder.getLocale());
        if (headerLang != null) {
            message = messageSource.getMessage(String.valueOf(errorCode.getCode()), args,
                    Locale.forLanguageTag(headerLang));
        }
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(BaseResult.ofFail(errorCode.getCode(), message).toString());
        response.getWriter().flush();
        response.getWriter().close();
    }
}
