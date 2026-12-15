package com.huake.erp.security.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.AgentAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI Agent 操作审计 Mapper（只增不删）
 *
 * @author kian
 * @since 2026-10-20
 */
@Mapper
public interface AgentAuditLogMapper extends BaseMapper<AgentAuditLog> {
}
