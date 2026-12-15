package com.huake.erp.mail.agent;

import com.huake.erp.common.config.agent.AgentAuditWriter;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.api.feign.RemoteAgentSecurityService;
import com.huake.erp.security.model.agent.AgentAuditLogDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 邮件服务的 AI Agent 审计写入：经 Feign 写入主服务审计表
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Component
public class AgentAuditFeignWriter implements AgentAuditWriter {

    @Resource
    private RemoteAgentSecurityService remoteAgentSecurityService;

    /**
     * 写入审计；失败只记 ERROR 日志，不影响业务
     *
     * @param logDto 审计记录
     */
    @Override
    public void write(AgentAuditLogDto logDto) {
        try {
            BaseResult<Boolean> result = remoteAgentSecurityService.writeAudit(logDto);
            if (result == null || !result.isSuccess()) {
                log.error("AGENT_AUDIT_WRITE_FAIL action={}, traceId={}, result={}", logDto.getAction(), logDto.getTraceId(), result);
            }
        } catch (Exception e) {
            log.error("AGENT_AUDIT_WRITE_FAIL action={}, traceId={}, error={}", logDto.getAction(), logDto.getTraceId(),
                    e.getMessage(), e);
        }
    }
}
