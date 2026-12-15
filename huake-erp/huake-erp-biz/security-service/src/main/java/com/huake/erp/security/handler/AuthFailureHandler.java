package com.huake.erp.security.handler;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.common.tools.exception.MultipartTenantAccountException;
import com.huake.erp.common.tools.util.ResponseResult;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.service.LoginAttemptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * @author Liuzy
 */
@Slf4j
@Component
public class AuthFailureHandler implements AuthenticationFailureHandler {
    @Resource
    private MessageSource messageSource;

    @Resource
    private LoginAttemptService loginAttemptService;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String errorMessage;
        int errorCode;
        String username = request.getParameter("username");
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
            // 账号不存在也计数：防止攻击者借"账号不存在/密码错误"的差异枚举有效账号（防爆破 P1）
            loginAttemptService.recordFailure(username);
        } else if (exception instanceof AccountException accountException) {
            errorMessage = accountException.getMessage();
            errorCode = accountException.getCode();
            args = accountException.getParams();
        } else if (exception instanceof BadCredentialsException) {
            errorMessage = AuthErrorCode.PWD_ERROR.getMessage();
            errorCode = AuthErrorCode.PWD_ERROR.getCode();
            // 账号维度失败计数 + 阶梯锁定（登录防爆破 P1）
            loginAttemptService.recordFailure(username);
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
        log.info("login failure reason:{}, uri:{}, username: {}", errorMessage, request.getRequestURI(), username);
        response.setContentType("application/json;charset=UTF-8");
        String message = messageSource.getMessage(String.valueOf(errorCode), args, UserLocaleContextHolder.getLocale());
        response.getWriter().write(BaseResult.ofFail(errorCode, message).toString());
        response.getWriter().flush();
        response.getWriter().close();
    }
}
