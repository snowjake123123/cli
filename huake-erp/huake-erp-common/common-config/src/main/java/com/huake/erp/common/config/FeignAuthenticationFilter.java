package com.huake.erp.common.config;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.config.auth.IgnoreAuthPath;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * feign请求认证过滤器：从请求头解析用户信息并设置到SecurityContext
 */
@Slf4j
public class FeignAuthenticationFilter extends OncePerRequestFilter {

    // feign请求标识头名称（从常量类获取）
    private final String feignHeaderName;
    // feign请求标识头值（从常量类获取）
    private final String feignHeaderValue;
    // 用户信息头名称（从常量类获取）
    private final String userInfoHeaderName;
    private final IgnoreAuthPath ignoreAuthPath;

    // 构造方法注入常量配置
    public FeignAuthenticationFilter(String feignHeaderName, String feignHeaderValue, String userInfoHeaderName, IgnoreAuthPath ignoreAuthPath) {
        this.feignHeaderName = feignHeaderName;
        this.feignHeaderValue = feignHeaderValue;
        this.userInfoHeaderName = userInfoHeaderName;
        this.ignoreAuthPath = ignoreAuthPath;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        // 1. 判断是否为feign请求
        String feignHeader = request.getHeader(feignHeaderName);
        if (!feignHeaderValue.equals(feignHeader) || ignoreAuthPath.isIgnorePath(request.getRequestURI())) {
            // 继续执行过滤器链
            filterChain.doFilter(request, response);
            return;
        }
        log.debug("检测到feign请求，开始解析用户信息");
        // 2. 获取并验证用户信息头
        String encodedUserInfo = request.getHeader(userInfoHeaderName);
        if (!StringUtils.hasText(encodedUserInfo)) {
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "feign请求缺少用户信息头");
            return;
        }
        try {
            // 3. Base64解码
            String userJson;
            try {
                byte[] decodedBytes = Base64.getDecoder().decode(encodedUserInfo);
                userJson = new String(decodedBytes, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "用户信息编码格式错误");
                log.error("Base64解码失败: {}", encodedUserInfo, e);
                return;
            }

            // 4. JSON反序列化为用户对象
            SecurityCurrentUser user;
            try {
                user = JSONObject.parseObject(userJson, SecurityCurrentUser.class);
            } catch (Exception e) {
                sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "用户信息格式错误");
                log.error("JSON解析失败: {}", userJson, e);
                return;
            }

            // 6. 构建权限集合（根据实际业务设置）
            List<GrantedAuthority> authorities = buildAuthorities(user);

            // 7. 创建认证对象（已认证状态）
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    user,               //  principal：用户信息
                    null,               //  credentials：密码（feign场景可为null）
                    authorities         //  权限集合（必须非null）
            );
            // 设置请求详情（如IP、会话ID等）
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // 8. 发布新 SecurityContext（不原地修改潜在共享上下文）
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            filterChain.doFilter(request, response);
            log.debug("feign用户认证成功，用户名: {}", user.getUserId());
        } catch (Exception e) {
            log.error("feign认证过滤器处理异常", e);
            sendErrorResponse(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "认证处理异常");
        }
    }

    /**
     * 构建用户权限集合
     */
    private List<GrantedAuthority> buildAuthorities(SecurityCurrentUser user) {
        // 实际业务中可从user对象获取权限列表
        // 示例：默认添加feign访问权限
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_feign_USER"));
    }

    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + status + ",\"message\":\"" + message + "\"}");
    }
}

