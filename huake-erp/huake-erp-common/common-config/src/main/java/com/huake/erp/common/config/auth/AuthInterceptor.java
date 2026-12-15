package com.huake.erp.common.config.auth;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

/**
 * 认证拦截器
 *
 * @author xiaokang
 * @since 2025-08-19
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /**
     * 历史 Feign 拦截器（common-config 2.14.0 ~ 2.17.0）在用户无在线凭证时写入的占位令牌。
     *
     * <p>该值在 Redis 中没有对应的会话，必须按「无凭证」处理，否则 Feign 请求会被
     * 误判为携带真实凭证而直接放行，跳过 SecurityCurrentUser 头的上下文恢复，
     * 下游 SecurityUtil.getUser() 返回 null 后抛出 NPE（被全局异常兜底成 500 服务异常）。</p>
     */
    private static final String LEGACY_PLACEHOLDER_TOKEN = "Bearer 991ada4976984850ac86a421034b3b8e";

    @Resource
    private IgnoreAuthPath ignoreAuthPath;


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 获取当前请求路径
        String requestPath = request.getRequestURI();
        String rpcRequest = request.getHeader(SecurityCons.FEIGN_REQUEST);
        // 非feign请求或者排除路径,直接返回true
        String authorization = request.getHeader(SecurityCons.AUTHORIZATION);
        boolean availableCredential = CharSequenceUtil.isNotBlank(authorization)
                && !LEGACY_PLACEHOLDER_TOKEN.equalsIgnoreCase(authorization.trim());
        if (availableCredential
                || !Objects.equals(SecurityCons.FEIGN_REQUEST_VALUE, rpcRequest)
                || ignoreAuthPath.isIgnorePath(requestPath)) {
            return true;
        }

        // RPC请求,校验用户信息
        String currentUserBody = request.getHeader(SecurityCons.SECURITY_CURRENT_USER);
        if (currentUserBody == null) {
            log.error("Feign请求缺少用户信息头,请求路径: {}, Feign-Request头: {}", requestPath, rpcRequest);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Type", "application/json;charset=utf-8");
            response.getWriter().write("未携带用户信息,无法访问该接口");
            return false;
        }

        try {
            // 解码用户信息 解析成SecurityCurrentUser对象
            byte[] decodedBytes = Base64.getDecoder().decode(currentUserBody);
            String userJson = new String(decodedBytes, StandardCharsets.UTF_8);
            log.info("Feign请求用户信息解析成功,用户信息: {}, 请求路径: {}", userJson, requestPath);
            SecurityCurrentUser securityCurrentUser = JSON.parseObject(userJson, SecurityCurrentUser.class);
            if (securityCurrentUser != null) {
                SecurityUserInfo securityUserInfo = new SecurityUserInfo();
                BeanUtil.copyProperties(securityCurrentUser, securityUserInfo);
                if (securityCurrentUser.getOriginalUserId() != null) {
                    SecurityUserInfo originalUser = new SecurityUserInfo();
                    originalUser.setUserId(securityCurrentUser.getOriginalUserId());
                    originalUser.setRealName(securityCurrentUser.getOriginalRealName());
                    originalUser.setOrgId(securityCurrentUser.getOrgId());
                    originalUser.setTenantId(securityCurrentUser.getTenantId());
                    securityUserInfo.setOriginalUser(originalUser);
                }
                HuakeSecurityContextHolder.setContext(securityUserInfo);
                if (securityCurrentUser.getOrgId() == null) {
                    // orgId 缺失时，下游所有按组织过滤的查询都会静默返回空结果（如联系人建档），
                    // 这里显式告警，避免表现为「数据查不到」却没有任何错误日志。
                    log.error("Feign请求用户信息缺少组织ID，下游按组织过滤的查询将返回空, 用户ID: {}, 请求路径: {}",
                            securityCurrentUser.getUserId(), requestPath);
                }
                log.debug("Feign请求用户信息设置成功,用户ID: {}, 请求路径: {}", securityCurrentUser.getUserId(), requestPath);
            } else {
                log.error("Feign请求用户信息解析失败,用户信息为null,请求路径: {}", requestPath);
            }
        } catch (Exception e) {
            log.error("Feign请求用户信息解析异常,请求路径: {}", requestPath, e);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 清空当前线程的上下文
        log.debug("afterCompletion, requestPath: {}", request.getRequestURI());
        HuakeSecurityContextHolder.clearContext();
    }

}
