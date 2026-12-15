package com.huake.erp.business.config;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Objects;
import java.util.Set;

/**
 * 本位币切换冻结写拦截器（GGXM-2285，TX-164）。
 *
 * <p>组织处于切换执行/恢复冻结期间，拦截该组织本位币相关域的全部外部写请求
 * （非 GET/HEAD/OPTIONS），读请求放行。域粒度策略：重算 62 表与锁定范围 21 表
 * 涉及的域（/biz /fms /wms /pm /ad /marketing /report /system）拦截；与本位币
 * 无关的协作/支撑域（{@link #UNRELATED_MODULE_PREFIXES}，邮件/聊天/客户/人事等）
 * 放行，避免切换窗口（分钟级）无关业务停摆。新业务域默认拦截，确认无本位币
 * 口径数据后再加入放行清单。Feign 内部链路放行，由各编排入口 checkNotFrozen 兜底。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Component
public class BaseCurrencyFreezeInterceptor implements HandlerInterceptor {

    /**
     * 与本位币无关的协作/支撑域前缀（重算 62 表与锁定范围 21 表均不涉及这些域的表），
     * 冻结窗口放行。/workflow 审批不放行：审批通过会经 Feign 回调触发单据金额写入链路。
     */
    private static final Set<String> UNRELATED_MODULE_PREFIXES = Set.of(
            "/user", "/crm", "/common", "/bp", "/mail", "/product", "/bom", "/files",
            "/message", "/co", "/hr", "/edm", "/account", "/chat", "/form");

    @Resource
    private BaseCurrencyFreezeService freezeService;

    /**
     * 冻结放行路径前缀（预留配置，逗号分隔）；切换触发走进程内事件不经 HTTP，当前无默认放行端点。
     */
    @Value("${baseCurrency.freeze.exclude-prefixes:}")
    private String excludePrefixes;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String method = request.getMethod();
        // 只拦截写请求；读请求冻结期间正常放行
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        String requestPath = withinContext(request);
        if (isExcluded(requestPath) || isUnrelatedModule(requestPath)) {
            return true;
        }
        // Feign 内部链路放行，由编排入口 checkNotFrozen 兜底
        if (Objects.equals(SecurityCons.FEIGN_REQUEST_VALUE, request.getHeader(SecurityCons.FEIGN_REQUEST))) {
            return true;
        }
        Long orgId = SecurityUtil.getCurrentOrgId();
        if (orgId == null || !freezeService.isFrozen(orgId)) {
            return true;
        }
        log.info("frozen org write blocked, orgId = {}, path = {}", orgId, requestPath);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Type", "application/json;charset=utf-8");
        response.getWriter().write(JSON.toJSONString(BaseResult.ofFail(freezeService.isPrechecking(orgId)
                ? AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING : AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN)));
        return false;
    }

    /**
     * 剥离 context-path 后的应用内路径（dev/uat 为 /api，prod 为空，剥除后前缀匹配两环境一致）。
     *
     * @param request 请求
     * @return 应用内路径（以 / 开头）
     */
    private String withinContext(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)
                ? uri.substring(contextPath.length())
                : uri;
    }

    /**
     * 判断路径是否命中本位币无关的协作/支撑域前缀。
     *
     * @param requestPath 应用内路径
     * @return true=放行
     */
    private boolean isUnrelatedModule(String requestPath) {
        return UNRELATED_MODULE_PREFIXES.stream().anyMatch(requestPath::startsWith);
    }

    /**
     * 判断路径是否命中放行前缀。
     *
     * @param requestPath 应用内路径
     * @return true=放行
     */
    private boolean isExcluded(String requestPath) {
        for (String prefix : excludePrefixes.split(",")) {
            if (CharSequenceUtil.isNotBlank(prefix) && requestPath.startsWith(prefix.trim())) {
                return true;
            }
        }
        return false;
    }
}
