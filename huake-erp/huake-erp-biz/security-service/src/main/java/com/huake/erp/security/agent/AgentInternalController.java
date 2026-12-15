package com.huake.erp.security.agent;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.security.model.agent.AgentAuditLogDto;
import com.huake.erp.security.model.agent.AgentAuthReqDto;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * AI Agent 内部接口：供邮件等独立服务经 Feign 完成令牌认证与审计写入
 *
 * <p>与 /security/user/** 相同为内部调用免登录接口，网关已禁止外部访问 /security/agent/**。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@IgnoreAuth
@RestController
@RequestMapping("/security/agent")
@Api(tags = "AI Agent 内部接口")
public class AgentInternalController {

    @Resource
    private AgentTokenService tokenService;

    @Resource
    private AgentAuditService auditService;

    /**
     * 令牌认证（与主服务 AgentAuthenticationFilter 同一套校验）
     *
     * @param reqDto 令牌、组织与客户端 IP
     * @return 认证结果
     */
    @PostMapping("authenticate")
    @ApiOperation("AI Agent 令牌认证（内部）")
    public BaseResult<AgentAuthRespDto> authenticate(@RequestBody AgentAuthReqDto reqDto) {
        try {
            return BaseResult.ofSuccess(tokenService.authenticate(reqDto.getApiKey(), reqDto.getOrgId(), reqDto.getClientIp(), 0));
        } catch (AgentAccessException e) {
            return AgentResults.fail(e);
        }
    }

    /**
     * 写入审计记录
     *
     * @param logDto 审计记录
     * @return 是否成功
     */
    @PostMapping("audit/write")
    @ApiOperation("AI Agent 审计写入（内部）")
    public BaseResult<Boolean> writeAudit(@RequestBody AgentAuditLogDto logDto) {
        auditService.write(logDto);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }
}
