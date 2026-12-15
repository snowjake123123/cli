package com.huake.erp.risk.controller;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.risk.model.vo.req.RiskCheckRequestVo;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.risk.service.RiskCheckService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 风控判定入口（供网关在转发前调用）
 * <p>网关透传 X-Token / Authorization，本服务复用同一 Redis 解析用户上下文</p>
 *
 * @author workbuddy
 * @since 2026-08-06
 */
@Slf4j
@RestController
@RequestMapping
public class RiskCheckController {

    @Resource
    private RiskCheckService riskCheckService;

    /**
     * 判定是否拦截（网关转发前调用）
     */
    @PostMapping("/risk/check")
    public RiskCheckResultVo check(@RequestHeader(value = "X-Token", required = false) String xToken,
                                   @RequestHeader(value = "Authorization", required = false) String authorization,
                                   @RequestBody RiskCheckRequestVo req) {
        try {
            resolveUser(xToken, authorization, req);
            return riskCheckService.check(req.getRequestUri());
        } catch (Exception e) {
            log.error("[risk] 判定异常，兜底放行 requestUri={}", req != null ? req.getRequestUri() : null, e);
            return new RiskCheckResultVo();
        } finally {
            SimpleUserContextHolder.clearContext();
        }
    }

    /**
     * 预览（不计数，仅返回当前命中态）
     */
    @PostMapping("/risk/preview")
    public RiskCheckResultVo preview(@RequestHeader(value = "X-Token", required = false) String xToken,
                                     @RequestHeader(value = "Authorization", required = false) String authorization,
                                     @RequestBody RiskCheckRequestVo req) {
        try {
            resolveUser(xToken, authorization, req);
            return riskCheckService.preview(req.getRequestUri());
        } finally {
            SimpleUserContextHolder.clearContext();
        }
    }

    private void resolveUser(String xToken, String authorization, RiskCheckRequestVo req) {
        String token = StrUtil.isNotBlank(xToken) ? xToken
                : (StrUtil.isNotBlank(authorization) ? authorization : req.getToken());
        if (StrUtil.isBlank(token)) {
            return;
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length());
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser(token);
        if (user != null) {
            SimpleUserContextHolder.setContext(user);
        }
    }
}
