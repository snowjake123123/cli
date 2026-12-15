package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.base.constants.AgentCons;

import javax.servlet.http.HttpServletRequest;

/**
 * AI Agent 路径匹配，兼容根路径部署与 context-path 部署
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentRequestPathMatcher {

    private AgentRequestPathMatcher() {
    }

    /**
     * 是否为 /agent/** 请求
     *
     * @param request 请求
     * @return 是否 Agent 路径
     */
    public static boolean matches(HttpServletRequest request) {
        if (isAgentPath(request.getServletPath())) {
            return true;
        }
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (CharSequenceUtil.isNotBlank(contextPath) && CharSequenceUtil.isNotBlank(uri) && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        return isAgentPath(uri);
    }

    /**
     * 是否为列出令牌账号可选组织的请求（该接口不需要组织 ID）
     *
     * @param request 请求
     * @return 是否组织列表路径
     */
    public static boolean isOrgList(HttpServletRequest request) {
        return isPath(request, AgentCons.ORG_LIST_PATH);
    }

    /**
     * 是否为 CLI 版本信息请求（不受最低版本拦截，版本过低的 CLI 才能执行 upgrade）
     *
     * @param request 请求
     * @return 是否版本信息路径
     */
    public static boolean isVersion(HttpServletRequest request) {
        return isPath(request, AgentCons.VERSION_PATH);
    }

    private static boolean isPath(HttpServletRequest request, String path) {
        if (path.equals(request.getServletPath())) {
            return true;
        }
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (CharSequenceUtil.isNotBlank(contextPath) && CharSequenceUtil.isNotBlank(uri) && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        return path.equals(uri);
    }

    /**
     * 路径是否为 /agent 或 /agent/ 开头
     *
     * @param path 路径
     * @return 是否 Agent 路径
     */
    private static boolean isAgentPath(String path) {
        return AgentCons.AGENT_ROOT.equals(path) || (path != null && path.startsWith(AgentCons.AGENT_ROOT + "/"));
    }
}
