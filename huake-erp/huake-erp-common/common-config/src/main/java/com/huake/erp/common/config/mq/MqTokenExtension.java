package com.huake.erp.common.config.mq;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.constant.UserConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * MQ消息Token扩展工具类
 * 提供统一的token获取和用户上下文属性提取功能
 *
 * @author 杨海生
 * @since 2025-7-31
 */
@Slf4j
public class MqTokenExtension {

    /**
     * 获取当前上下文中的token
     * 优先从HTTP请求中获取，如果拿不到则从SecurityUtil的getUser方法中获取
     *
     * @return token字符串，如果获取不到返回null
     */
    public static String getToken() {
        // 首先尝试从HTTP请求中获取token
        String token = getTokenFromRequest();
        if (token != null && !token.isEmpty()) {
            return token;
        }

        // 如果请求中拿不到，则从SecurityUtil的getUser方法中获取
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            if (user != null && user.getAccessToken() != null) {
                log.debug("从SecurityUtil.getUser().getAccessToken()中获取token信息");
                return user.getAccessToken();
            }
        } catch (Exception e) {
            log.debug("从SecurityUtil.getUser()获取token失败", e);
        }

        return null;
    }

    /**
     * 获取用户上下文相关的属性Map
     * 包含token、userId、orgId等信息
     *
     * @return 包含用户上下文信息的Map
     */
    public static Map<String, String> getUserContextProperties() {
        Map<String, String> properties = new HashMap<>();

        try {
            // 添加token
            String token = getToken();
            if (token != null && !token.isEmpty()) {
                properties.put(UserConstants.MESSAGE_TOKEN_PROPERTY, token);
            }

            // 添加用户相关信息
            SecurityUserInfo user = SecurityUtil.getUser();
            if (user != null) {
                if (user.getUserId() != null) {
                    properties.put(UserConstants.MESSAGE_USER_ID_PROPERTY, user.getUserId().toString());
                }
                if (user.getOrgId() != null) {
                    properties.put(UserConstants.MESSAGE_ORG_ID_PROPERTY, user.getOrgId().toString());
                }
            }
        } catch (Exception e) {
            log.debug("获取用户上下文属性失败", e);
        }

        return properties;
    }

    /**
     * 从HTTP请求中获取token
     */
    private static String getTokenFromRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String authorization = request.getHeader("Authorization");
                if (authorization != null && authorization.startsWith("Bearer ")) {
                    return authorization.substring(7);
                }
                return authorization;
            }
        } catch (Exception e) {
            log.debug("无法从请求中获取token", e);
        }
        return null;
    }
}