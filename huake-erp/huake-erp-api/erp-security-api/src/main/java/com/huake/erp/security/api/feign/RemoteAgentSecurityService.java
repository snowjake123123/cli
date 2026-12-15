package com.huake.erp.security.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.agent.AgentAuditLogDto;
import com.huake.erp.security.model.agent.AgentAuthReqDto;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * AI Agent 认证与审计内部接口（供邮件等独立服务调用；网关禁止外部访问 /security/agent/**）
 *
 * @author kian
 * @since 2026-10-20
 */
@IgnoreAuth
@FeignClient(contextId = "remoteAgentSecurityService", value = ServiceNameConstants.SECURITY_SERVICE, path = "security/agent")
public interface RemoteAgentSecurityService {

    /**
     * 校验 API 令牌与组织，返回该组织下的用户信息（含三级授权与限流）
     *
     * @param reqDto 令牌、组织与客户端 IP
     * @return 认证结果
     */
    @PostMapping("authenticate")
    BaseResult<AgentAuthRespDto> authenticate(@RequestBody AgentAuthReqDto reqDto);

    /**
     * 写入一条审计记录
     *
     * @param logDto 审计记录
     * @return 是否成功
     */
    @PostMapping("audit/write")
    BaseResult<Boolean> writeAudit(@RequestBody AgentAuditLogDto logDto);
}
