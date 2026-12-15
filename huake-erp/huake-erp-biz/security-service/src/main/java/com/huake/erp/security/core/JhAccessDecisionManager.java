package com.huake.erp.security.core;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDecisionManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.ConfigAttribute;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.FilterInvocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;

import static com.huake.erp.model.base.constants.CommonCachePrefix.ROLE_PREFIX_SUB;

/**
 * 做出最终访问控制(授权)决策。
 *
 * @author Liuzy
 * @since 2022-11-28
 */
@Slf4j
public class JhAccessDecisionManager implements AccessDecisionManager {
    private final CustomRolePermission customRolePermission;

    public JhAccessDecisionManager(CustomRolePermission customRolePermission) {
        this.customRolePermission = customRolePermission;
    }

    /**
     * decide 方法是判定是否拥有权限的决策方法
     *
     * @param authentication   是OauthUserDetailsServices中循环添加到 GrantedAuthority 对象中的权限信息集合.
     * @param object           当前的请求 路径 url
     * @param configAttributes 当前请求url 所需要的权限
     */
    @Override
    public void decide(Authentication authentication, Object object, Collection<ConfigAttribute> configAttributes)
            throws AccessDeniedException, InsufficientAuthenticationException {
        if (isNotRequest(object)) {
            return;
        }
        boolean isAuthenticated = isAuthenticated(authentication); // 是否经过认证
        if (!isAuthenticated) {
            throw new AccessDeniedException("没有权限");
        }
        // 无 URL 权限要求（request_path 未配置，或 security.url-permission-enabled=false 时 getAttributes 返回空）
        // 一律仅要求登录即可放行，保持历史"request_path 全空"的鉴权行为
        if (isNoAttribute(configAttributes)) {
            return;
        }
        List<String> attributes = collectionConvertList(configAttributes);
        if (isPrimOrAuth(attributes)) {
            return;
        }
        boolean hasRole = customRolePermission.hasRole(authentication, object, configAttributes);
        if (hasRole) {
            return;
        }
        List<String> permissionList = getPermission(authentication);
        boolean hasPermission = new HashSet<>(permissionList).containsAll(attributes);
        if (hasPermission) {
            return;
        }
        throw new AccessDeniedException("没有权限");
    }

    @Override
    public boolean supports(ConfigAttribute attribute) {
        return true;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return true;
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication.isAuthenticated();
    }


    private List<String> collectionConvertList(Collection<ConfigAttribute> configAttributes) {
        List<String> list = new ArrayList<>();
        configAttributes.forEach(n -> list.add(n.toString()));
        return list;
    }

    private boolean isNoAttribute(Collection<ConfigAttribute> configAttributes) {
        return configAttributes == null || configAttributes.isEmpty();
    }

    private boolean isNotRequest(Object object) {
        FilterInvocation filterInvocation = (FilterInvocation) object;
        return filterInvocation.getRequestUrl().equals("/");
    }

    private boolean isPrimOrAuth(List<String> attributes) {
        if (attributes.size() == 1) {
            return "permitAll".equals(attributes.get(0)) || "authenticated".equals(attributes.get(0));
        }
        return false;
    }

    private List<String> getPermission(Authentication authentication) {
        List<String> permissionList = new ArrayList<>();
        authentication.getAuthorities().forEach(
                n -> {
                    if (!n.getAuthority().startsWith(ROLE_PREFIX_SUB)) {
                        permissionList.add(n.getAuthority());
                    }
                }
        );
        return permissionList;
    }

}
