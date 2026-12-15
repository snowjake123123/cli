package com.huake.erp.security.entrypoint;

import cn.hutool.http.HttpStatus;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 未登录访问统一处理
 *
 * @author Liuzy
 * @since 2023-06-19
 */
@Slf4j
public class HuakeTokenEntryPoint implements AuthenticationEntryPoint {
    /**
     * 如果用户未经身份验证或是身份验证异常，则启动身份验证
     *
     * @param request       that resulted in an <code>AuthenticationException</code>
     * @param response      so that the user agent can begin authentication
     * @param authException that caused the invocation
     * @throws IOException 如果发生输入或输出异常
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException)
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        log.error("未登录访问统一处理 {}", request.getRequestURI());
        response.getWriter().write(BaseResult.ofFail(HttpStatus.HTTP_FORBIDDEN, "请登录访问").toString());
    }
}
