package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.IdUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * AI Agent 请求上下文：读取请求头、请求属性，生成链路 ID、获取客户端 IP
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentRequestContext {

    /** 请求头值最大保留长度，防止异常超长值写入审计 */
    private static final int MAX_HEADER_LENGTH = 64;

    private AgentRequestContext() {
    }

    /**
     * 当前请求，非 Web 线程返回 null
     *
     * @return 请求
     */
    public static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    /**
     * 当前请求是否已通过 Agent 令牌认证
     *
     * @return 是否已认证
     */
    public static boolean isAgentRequest() {
        HttpServletRequest request = currentRequest();
        return request != null && Boolean.TRUE.equals(request.getAttribute(AgentCons.ATTR_AUTHENTICATED));
    }

    /**
     * 读取请求头并截断
     *
     * @param name 名称
     * @return 值，缺省 null
     */
    public static String header(String name) {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String value = request.getHeader(name);
        if (CharSequenceUtil.isBlank(value)) {
            return null;
        }
        value = value.trim();
        return value.length() > MAX_HEADER_LENGTH ? value.substring(0, MAX_HEADER_LENGTH) : value;
    }

    /**
     * 用户原始指令：CLI 用请求头传入触发本条命令的用户原话（UTF-8 URL 编码），解码失败按原文，超长截断
     *
     * @return 原始指令；未传为 null
     */
    public static String userPrompt() {
        // 不走 header() 的通用截断：编码后的原文较长，先解码再按字数截断
        HttpServletRequest request = currentRequest();
        String value = request == null ? null : request.getHeader(AgentCons.USER_PROMPT_HEADER);
        if (CharSequenceUtil.isBlank(value)) {
            return null;
        }
        if (value.indexOf('%') >= 0 || value.indexOf('+') >= 0) {
            try {
                value = URLDecoder.decode(value, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                // 非法编码按原文保存
            }
        }
        value = value.trim();
        return value.length() > AgentCons.USER_PROMPT_MAX_LENGTH ? value.substring(0, AgentCons.USER_PROMPT_MAX_LENGTH) : value;
    }

    /**
     * 当前请求的 Agent 名称：CLI 对非 ASCII 名称（如“千问”）做 UTF-8 URL 编码后传输，这里解码，
     * 再按支持列表规整（忽略大小写、空格、连字符、下划线），不在列表中的记为 Other，保证操作记录可按 Agent 筛选
     *
     * @return 支持列表中的名称
     */
    public static String agentName() {
        String value = header(AgentCons.AGENT_NAME_HEADER);
        if (value != null && value.indexOf('%') >= 0) {
            try {
                value = URLDecoder.decode(value, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                value = null;
            }
        }
        String key = agentKey(value);
        if (CharSequenceUtil.isNotEmpty(key)) {
            for (String name : AgentCons.SUPPORTED_AGENT_NAMES) {
                if (agentKey(name).equals(key)) {
                    return name;
                }
            }
            if ("qwen".equals(key) || "通义千问".equals(key)) {
                return "千问";
            }
        }
        return AgentCons.AGENT_OTHER;
    }

    private static String agentKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]", "");
    }

    /**
     * 读取请求属性
     *
     * @param name 名称
     * @return 值
     */
    public static Object attribute(String name) {
        HttpServletRequest request = currentRequest();
        return request == null ? null : request.getAttribute(name);
    }

    /**
     * 写入请求属性（非 Web 线程忽略）
     *
     * @param name  名称
     * @param value 值
     */
    public static void setAttribute(String name, Object value) {
        HttpServletRequest request = currentRequest();
        if (request != null) {
            request.setAttribute(name, value);
        }
    }

    /**
     * 当前链路 ID：优先请求头，其次已生成的属性，都没有则生成并缓存
     *
     * @param request 请求
     * @return 链路 ID
     */
    public static String traceId(HttpServletRequest request) {
        Object exists = request.getAttribute(AgentCons.ATTR_TRACE_ID);
        if (exists != null) {
            return String.valueOf(exists);
        }
        String traceId = request.getHeader(AgentCons.TRACE_ID_HEADER);
        if (CharSequenceUtil.isBlank(traceId) || traceId.length() > MAX_HEADER_LENGTH) {
            traceId = "tr_" + IdUtil.fastSimpleUUID();
        }
        request.setAttribute(AgentCons.ATTR_TRACE_ID, traceId);
        return traceId;
    }

    /**
     * 客户端 IP：优先 X-Forwarded-For 第一个地址
     *
     * @param request 请求
     * @return IP
     */
    public static String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (CharSequenceUtil.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            ip = ip.split(",")[0].trim();
        } else {
            ip = request.getHeader("X-Real-IP");
        }
        if (CharSequenceUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip != null && ip.length() > MAX_HEADER_LENGTH ? ip.substring(0, MAX_HEADER_LENGTH) : ip;
    }

    /**
     * 回传本次请求生效的组织（主服务、邮件服务的 Agent 认证过滤器共用）：认证通过的 /agent/** 响应都带，
     * CLI 据此在结果中标明数据来自哪个组织；组织名 UTF-8 URL 编码
     *
     * @param response 响应
     * @param user     认证得到的组织用户
     */
    public static void writeOrgHeaders(HttpServletResponse response, SecurityUserInfo user) {
        if (user == null || user.getOrgId() == null) {
            return;
        }
        response.setHeader(AgentCons.ORG_ID_HEADER, String.valueOf(user.getOrgId()));
        if (CharSequenceUtil.isNotBlank(user.getOrgName())) {
            response.setHeader(AgentCons.ORG_NAME_HEADER, URLEncoder.encode(user.getOrgName(), StandardCharsets.UTF_8));
        }
    }
}
