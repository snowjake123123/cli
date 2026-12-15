package com.huake.erp.common.config.agent;

import com.huake.erp.security.model.agent.AgentAuditLogDto;

/**
 * AI Agent 审计写入接口：主服务直接写库，独立服务（如邮件）经 Feign 写入主服务
 *
 * @author kian
 * @since 2026-10-20
 */
public interface AgentAuditWriter {

    /**
     * 写入一条审计记录；实现方不得抛出异常影响业务
     *
     * @param logDto 审计记录
     */
    void write(AgentAuditLogDto logDto);
}
