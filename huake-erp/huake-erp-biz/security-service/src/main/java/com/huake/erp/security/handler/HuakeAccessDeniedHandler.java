package com.huake.erp.security.handler;

import cn.hutool.http.HttpStatus;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Slf4j
public class HuakeAccessDeniedHandler implements AccessDeniedHandler {
    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        log.error("认证失败请求URL:{}", request.getRequestURI());
        log.error(accessDeniedException.toString(), accessDeniedException);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(BaseResult
                .ofFail(HttpStatus.HTTP_UNAUTHORIZED, "没有权限,请联系管理员").toString());
    }
}
