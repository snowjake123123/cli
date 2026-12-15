package com.huake.erp.security.filter;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityResource;
import com.huake.erp.security.service.SecurityResourceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.ConfigAttribute;
import org.springframework.security.access.SecurityConfig;
import org.springframework.security.web.FilterInvocation;
import org.springframework.security.web.access.intercept.FilterInvocationSecurityMetadataSource;
import org.springframework.util.AntPathMatcher;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 根据原始的权限标识查初始化一个租户全部的权限
 *
 * @author Liuzy
 * @since 2023-06-25
 */
@Slf4j
public class HuakeSecurityMetadataSourceFilter implements FilterInvocationSecurityMetadataSource {
    private final Map<String, Collection<ConfigAttribute>> resourceMap = new HashMap<>();
    private SecurityResourceService resourceService;

    /**
     * 是否启用基于 URL(request_path) 的接口级权限校验。
     * false 时 getAttributes 直接返回空集合（不加载资源、不做 URL 匹配），
     * 由 JhAccessDecisionManager 对空属性集合判定为"仅要求登录"放行。
     */
    private boolean urlPermissionEnabled = false;

    public SecurityResourceService getResourceService() {
        return resourceService;
    }

    public void setResourceService(SecurityResourceService resourceService) {
        this.resourceService = resourceService;
    }

    public boolean isUrlPermissionEnabled() {
        return urlPermissionEnabled;
    }

    public void setUrlPermissionEnabled(boolean urlPermissionEnabled) {
        this.urlPermissionEnabled = urlPermissionEnabled;
    }

    private synchronized void loadResourceDefine() {
        try {
            Long tenantId = SecurityUtil.getUser().getTenantId();
            List<SecurityResource> menuResourceList = resourceService.findAllResource(tenantId);
            for (SecurityResource resource : menuResourceList) {
                Collection<ConfigAttribute> configAttributes = new ArrayList<>();
                List<String> permissionList = Stream.of(resource).map(SecurityResource::getPermission).toList();
                for (String permissionCode : permissionList) {
                    if (CharSequenceUtil.isNotBlank(permissionCode)) {
                        ConfigAttribute attribute = new SecurityConfig(permissionCode);
                        configAttributes.add(attribute);
                    }
                }
                resourceMap.put(resource.getAction(), configAttributes);
            }
        } catch (Exception e) {
//            log.error(e.toString(), e);
        }

    }

    public Collection<ConfigAttribute> getAttributes(Object object) throws IllegalArgumentException {
        // 开关关闭：不做 URL(request_path) 级权限校验，返回空集合（仅要求登录）
        if (!urlPermissionEnabled) {
            return Collections.emptyList();
        }
        if (resourceMap.isEmpty()) {
            loadResourceDefine();
        }
        HttpServletRequest request = ((FilterInvocation) object).getHttpRequest();
        AntPathMatcher matcher;

        String resUrl;
        String tempUrl;
        String requestRUL = request.getRequestURI();
        for (String iterNext : resourceMap.keySet()) {
            if (CharSequenceUtil.isNotBlank(iterNext)) {
                resUrl = iterNext;
                tempUrl = resUrl;
                if (CharSequenceUtil.endWith(resUrl, "/")) {
                    resUrl = resUrl + "**";
                } else {
                    resUrl = resUrl + "/**";
                }
                matcher = new AntPathMatcher();
                if (matcher.match(resUrl, requestRUL)) {
                    return resourceMap.get(tempUrl);
                }
            }

        }
        return Collections.emptyList();
    }

    @Override
    public Collection<ConfigAttribute> getAllConfigAttributes() {
        if (CollUtil.isEmpty(resourceMap)) {
            return Collections.emptyList();
        } else {
            List<ConfigAttribute> configAttributes = new ArrayList<>();
            for (Map.Entry<String, Collection<ConfigAttribute>> ignored : resourceMap.entrySet()) {
                configAttributes.addAll(ignored.getValue());
            }
            return configAttributes;
        }
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return true;
    }
}
