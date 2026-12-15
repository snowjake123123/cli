package com.huake.erp.agent.service;

/**
 * AI Agent 命令定义（命令注册表条目）
 *
 * @param group       命令组
 * @param command     CLI 命令
 * @param action      服务端动作
 * @param write       是否写操作（需预览确认）
 * @param description 说明
 * @param anyOf       任一满足即可用的权限码，空表示只要求已认证
 * @author kian
 * @since 2026-10-20
 */
public record AgentCapabilityDef(String group, String command, String action, boolean write, String description,
                                 String... anyOf) {
}
