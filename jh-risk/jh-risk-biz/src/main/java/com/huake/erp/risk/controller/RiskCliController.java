package com.huake.erp.risk.controller;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.risk.model.enums.RiskCliReasonEnum;
import com.huake.erp.risk.model.vo.req.RiskCliMeterReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCliMeterRespVo;
import com.huake.erp.risk.service.RiskCliMeterService;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;

/**
 * CLI/Agent 渠道风控计量入口（GGXM-7458）。
 *
 * <p>供主服务 Agent/CLI 渠道在已认证用户上下文中服务端调用，不经网页网关浏览拦截器。
 * 路径位于 {@code /risk/cli/**}（无 {@code /system} 前缀），不触发管理端鉴权拦截器。</p>
 *
 * <p>身份支持两种来源，且均不接受请求体自报租户：</p>
 * <ol>
 *   <li>用户 Token：{@code X-Token}/{@code Authorization}，适用于携带网页登录态的调用；</li>
 *   <li>服务间可信头：仅当服务端配置了 {@code risk.inner.secret} 且请求 {@code X-Risk-Inner-Secret}
 *       校验通过时，才信任 {@code X-Risk-User-*} 身份头。CLI 经 API 令牌换用户、没有用户 JWT，
 *       由主服务在服务端填入已认证身份。未配置密钥时身份头一律忽略，防止外部伪造。</li>
 * </ol>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Slf4j
@RestController
@RequestMapping("/risk/cli")
public class RiskCliController {

    /** 服务间共享密钥请求头 */
    public static final String HEADER_INNER_SECRET = "X-Risk-Inner-Secret";
    /** 服务间透传：用户 ID */
    public static final String HEADER_USER_ID = "X-Risk-User-Id";
    /** 服务间透传：租户 ID */
    public static final String HEADER_TENANT_ID = "X-Risk-Tenant-Id";
    /** 服务间透传：组织 ID */
    public static final String HEADER_ORG_ID = "X-Risk-Org-Id";
    /** 服务间透传：用户姓名（UTF-8 编码，可选） */
    public static final String HEADER_REAL_NAME = "X-Risk-User-Name";
    /** 服务间透传：用户工号（可选） */
    public static final String HEADER_USER_NO = "X-Risk-User-No";

    @Resource
    private RiskCliMeterService riskCliMeterService;

    /**
     * 服务间调用共享密钥；为空时禁用可信身份头模式，只接受用户 Token。
     */
    @Value("${risk.inner.secret:}")
    private String innerSecret;

    /**
     * CLI 计量判定：频率冷却、详情档案去重计数、列表返回量去重，以及锁定/豁免状态。
     *
     * @param xToken       网关注入的 X-Token
     * @param authorization Authorization 头（Bearer 可选）
     * @param secretHeader 服务间共享密钥
     * @param userIdHeader 服务间透传用户 ID
     * @param tenantIdHeader 服务间透传租户 ID
     * @param orgIdHeader  服务间透传组织 ID
     * @param realNameHeader 服务间透传用户姓名
     * @param userNoHeader 服务间透传用户工号
     * @param req          计量请求
     * @return 判定结果（HTTP 始终 200，按 allowed/reason 处理；调用方对超时/非 200 应 fail-closed）
     */
    @PostMapping("/meter")
    public RiskCliMeterRespVo meter(
            @RequestHeader(value = "X-Token", required = false) String xToken,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = HEADER_INNER_SECRET, required = false) String secretHeader,
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_TENANT_ID, required = false) String tenantIdHeader,
            @RequestHeader(value = HEADER_ORG_ID, required = false) String orgIdHeader,
            @RequestHeader(value = HEADER_REAL_NAME, required = false) String realNameHeader,
            @RequestHeader(value = HEADER_USER_NO, required = false) String userNoHeader,
            @RequestBody(required = false) RiskCliMeterReqVo req) {
        try {
            SimpleUserInfo riskUser = resolveUser(xToken, authorization, secretHeader,
                    userIdHeader, tenantIdHeader, orgIdHeader, realNameHeader, userNoHeader);
            if (riskUser != null) {
                SimpleUserContextHolder.setContext(riskUser);
            }
            return riskCliMeterService.meter(req, riskUser);
        } catch (InnerAuthException e) {
            log.warn("[risk-cli] 服务间计量调用鉴权失败: {}", e.getMessage());
            return unavailable("内部服务鉴权失败，已拒绝本次风控计量");
        } catch (Exception e) {
            log.error("[risk-cli] 计量接口异常，按 RISK_UNAVAILABLE 拒绝", e);
            return unavailable(RiskCliReasonEnum.RISK_UNAVAILABLE.getMessage());
        } finally {
            SimpleUserContextHolder.clearContext();
        }
    }

    /**
     * 解析风控归属用户：优先校验服务间密钥身份头，否则回退用户 Token。
     */
    private SimpleUserInfo resolveUser(String xToken, String authorization, String secretHeader,
                                       String userIdHeader, String tenantIdHeader, String orgIdHeader,
                                       String realNameHeader, String userNoHeader) {
        boolean secretConfigured = StrUtil.isNotBlank(innerSecret);
        boolean innerAttempt = StrUtil.isNotBlank(secretHeader);
        if (secretConfigured && innerAttempt) {
            if (!constantTimeEquals(innerSecret.trim(), secretHeader.trim())) {
                throw new InnerAuthException("共享密钥不匹配");
            }
            SimpleUserInfo user = new SimpleUserInfo();
            user.setUserId(parseLong(userIdHeader));
            user.setTenantId(parseLong(tenantIdHeader));
            user.setOrgId(parseLong(orgIdHeader));
            user.setRealName(headerDecode(realNameHeader));
            user.setUserNo(StrUtil.trimToNull(userNoHeader));
            // 服务间透传的是令牌归属员工本人（非网页切换账号），原始归属指向自己，
            // 与 SecurityUtil.getOriginSimpleUser 的归属口径保持一致。
            user.setOriginalUserId(user.getUserId());
            user.setOriginalOrgId(user.getOrgId());
            user.setOriginalRealName(user.getRealName());
            user.setOriginalUserNo(user.getUserNo());
            return user;
        }

        String token = StrUtil.isNotBlank(xToken) ? xToken : authorization;
        if (StrUtil.isNotBlank(token) && token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length());
        }
        if (StrUtil.isBlank(token)) {
            return null;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser(token);
        if (user != null) {
            SimpleUserContextHolder.setContext(user);
        }
        // 切换账号场景归属原始账号；无原始信息时回退当前解析用户
        SimpleUserInfo origin = SecurityUtil.getOriginSimpleUser();
        return origin != null && origin.getUserId() != null ? origin : user;
    }

    /**
     * 恒定时间比较共享密钥，降低时序探测风险。
     */
    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private Long parseLong(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String headerDecode(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return URLDecoder.decode(value.trim(), StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return value.trim();
        }
    }

    private RiskCliMeterRespVo unavailable(String message) {
        return RiskCliMeterRespVo.deny(RiskCliReasonEnum.RISK_UNAVAILABLE.name(), message, new Date());
    }

    /**
     * 服务间鉴权失败标记异常，仅用于内部控制流，不向外暴露细节。
     */
    private static class InnerAuthException extends RuntimeException {
        InnerAuthException(String message) {
            super(message);
        }
    }
}
