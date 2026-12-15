package com.huake.erp.security.filter;

import org.springframework.security.access.AccessDecisionManager;
import org.springframework.security.access.SecurityMetadataSource;
import org.springframework.security.access.intercept.InterceptorStatusToken;
import org.springframework.security.web.FilterInvocation;
import org.springframework.security.web.access.intercept.FilterInvocationSecurityMetadataSource;
import org.springframework.security.web.access.intercept.FilterSecurityInterceptor;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.io.IOException;

/**
 * 通过过滤器实现对HTTP资源执行安全处理。
 * 此安全拦截器所需的SecurityMetadataSource类型为FilterInvocationSecurityMetadataSource。
 *
 * @author Liuzy
 * @since 2023-06-25
 */
public class HuakeFilterSecurityInterceptor extends FilterSecurityInterceptor {
    private FilterInvocationSecurityMetadataSource metadataSourceFilter;

    private AccessDecisionManager accessDecisionManager;

    /**
     * Instantiates a new Huake filter security interceptor.
     *
     * @param metadataSourceFilter  the metadata source filter
     * @param accessDecisionManager the access decision manager
     */
    public HuakeFilterSecurityInterceptor(
            HuakeSecurityMetadataSourceFilter metadataSourceFilter,
            AccessDecisionManager accessDecisionManager
    ) {
        this.metadataSourceFilter = metadataSourceFilter;
        this.accessDecisionManager = accessDecisionManager;
        super.setAccessDecisionManager(accessDecisionManager);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        invoke(new FilterInvocation(request, response, chain));
    }

    @Override
    public void invoke(FilterInvocation filterInvocation) throws IOException, ServletException {
        InterceptorStatusToken token = super.beforeInvocation(filterInvocation);

        try {
            filterInvocation.getChain().doFilter(filterInvocation.getRequest(), filterInvocation.getResponse());
        } finally {
            super.finallyInvocation(token);
        }
        super.afterInvocation(token, filterInvocation.getRequestUrl());
    }

    @Override
    public FilterInvocationSecurityMetadataSource getSecurityMetadataSource() {
        return this.metadataSourceFilter;
    }

    @Override
    public void setSecurityMetadataSource(FilterInvocationSecurityMetadataSource newSource) {
        this.metadataSourceFilter = newSource;
    }

    @Override
    public SecurityMetadataSource obtainSecurityMetadataSource() {
        return this.metadataSourceFilter;
    }

    @Override
    public AccessDecisionManager getAccessDecisionManager() {
        return accessDecisionManager;
    }

    @Override
    public void setAccessDecisionManager(AccessDecisionManager accessDecisionManager) {
        this.accessDecisionManager = accessDecisionManager;
    }
}
