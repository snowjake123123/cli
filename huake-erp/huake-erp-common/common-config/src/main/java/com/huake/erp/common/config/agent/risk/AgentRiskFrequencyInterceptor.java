package com.huake.erp.common.config.agent.risk;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.agent.AgentRequestPathMatcher;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;

/**
 * Agent/CLI 渠道风控频率拦截器（GGXM-7458）。
 *
 * <p>位于 Agent 令牌认证过滤器之后、业务 Controller 之前，对业务命令统一调用 jh-risk
 * {@code FREQUENCY} 计量：按 租户+组织+员工 聚合该员工全部 CLI 令牌，命中冷却或用户级锁定时
 * 直接返回，不进入业务方法。元数据/帮助类接口（{@code /agent/meta/**}）不计量，风控故障时豁免。</p>
 *
 * <p>故障策略：{@code failClosed=true}（默认）时身份缺失、风控不可用、响应异常一律拒绝敏感业务请求；
 * 显式关闭后降级放行并告警。详情/列表档案计量见 {@link AgentRiskMeterAspect}。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Slf4j
public class AgentRiskFrequencyInterceptor implements HandlerInterceptor {

    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final int HTTP_FORBIDDEN = 403;
    private static final int HTTP_SERVICE_UNAVAILABLE = 503;

    private static final String METRIC_FREQUENCY = "FREQUENCY";
    private static final String REASON_COOLDOWN = "COOLDOWN";
    private static final String REASON_BLOCKED = "BLOCKED";
    private static final String REASON_RISK_UNAVAILABLE = "RISK_UNAVAILABLE";

    private final AgentRiskMeterClient meterClient;

    private final boolean failClosed;

    public AgentRiskFrequencyInterceptor(AgentRiskMeterClient meterClient, boolean failClosed) {
        this.meterClient = meterClient;
        this.failClosed = failClosed;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!AgentRequestPathMatcher.matches(request)) {
            return true;
        }
        String uri = request.getRequestURI();
        if (isExemptMeta(uri)) {
            return true;
        }

        SimpleUserInfo user = currentUser();
        if (!isComplete(user)) {
            log.warn("[agent-risk] 无法确认 Agent 登录身份，failClosed={}, uri={}", failClosed, uri);
            if (failClosed) {
                return reject(response, HTTP_SERVICE_UNAVAILABLE, AgentErrorCode.RISK_UNAVAILABLE, null, null);
            }
            return true;
        }

        AgentRiskMeterClient.Decision decision;
        try {
            decision = meterClient.meter(user, METRIC_FREQUENCY, uri, null, null,
                    AgentRateLimiter.weight(uri));
        } catch (Exception e) {
            log.warn("[agent-risk] 频率计量调用异常，failClosed={}, userId={}, uri={}",
                    failClosed, user.getUserId(), uri, e);
            if (failClosed) {
                return reject(response, HTTP_SERVICE_UNAVAILABLE, AgentErrorCode.RISK_UNAVAILABLE, null, null);
            }
            return true;
        }

        if (decision.isAllowed()) {
            return true;
        }

        String reason = decision.getReason();
        String message = decision.getMessage();
        Long retryAfter = decision.getRetryAfterSeconds();

        if (REASON_BLOCKED.equals(reason)) {
            log.warn("[agent-risk] CLI 命中风控锁定，userId={}, orgId={}, uri={}, msg={}",
                    user.getUserId(), user.getOrgId(), uri, message);
            return reject(response, HTTP_FORBIDDEN, AgentErrorCode.RISK_BLOCKED, message, null);
        }

        if (REASON_RISK_UNAVAILABLE.equals(reason)) {
            log.warn("[agent-risk] 风控返回不可用，failClosed={}, userId={}, uri={}, msg={}",
                    failClosed, user.getUserId(), uri, message);
            if (failClosed) {
                return reject(response, HTTP_SERVICE_UNAVAILABLE, AgentErrorCode.RISK_UNAVAILABLE, message, null);
            }
            return true;
        }

        if (REASON_COOLDOWN.equals(reason)) {
            log.warn("[agent-risk] CLI 触发频率冷却，userId={}, uri={}, retryAfter={}, msg={}",
                    user.getUserId(), uri, retryAfter, message);
        } else {
            log.warn("[agent-risk] CLI 频率计量拒绝 reason={}, userId={}, uri={}, msg={}",
                    reason, user.getUserId(), uri, message);
        }
        return reject(response, HTTP_TOO_MANY_REQUESTS, AgentErrorCode.RISK_RATE_LIMITED, message, retryAfter);
    }

    private boolean isExemptMeta(String uri) {
        return uri != null && uri.contains(AgentCons.AGENT_ROOT + "/meta/");
    }

    private SimpleUserInfo currentUser() {
        try {
            return SecurityUtil.getSimpleUser();
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isComplete(SimpleUserInfo user) {
        return user != null && user.getUserId() != null && user.getTenantId() != null && user.getOrgId() != null;
    }

    private boolean reject(HttpServletResponse response, int httpStatus, ErrorCodeModel errorCode,
                           String message, Long retryAfterSeconds) throws java.io.IOException {
        String text = StrUtil.blankToDefault(message, errorCode.getMessage());
        if (retryAfterSeconds != null && retryAfterSeconds > 0) {
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        }
        response.setStatus(httpStatus);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(JSON.toJSONString(BaseResult.ofFail(errorCode.getCode(), text)));
        response.getWriter().flush();
        return false;
    }
}
