package com.huake.erp.security.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.AgentApiToken;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI Agent API 令牌 Mapper
 *
 * <p>认证时还没有用户上下文，表已加入租户拦截忽略清单；所有查询必须显式带令牌哈希或账号、租户条件。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface AgentApiTokenMapper extends BaseMapper<AgentApiToken> {
}
