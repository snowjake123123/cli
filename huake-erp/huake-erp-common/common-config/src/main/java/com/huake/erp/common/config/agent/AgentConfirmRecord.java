package com.huake.erp.common.config.agent;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 确认令牌记录（存 Redis）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
public class AgentConfirmRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 租户 ID */
    private Long tenantId;

    /** 组织 ID */
    private Long orgId;

    /** 用户 ID */
    private Long userId;

    /** 动作 */
    private String action;

    /** 请求体哈希 */
    private String bodyHash;

    /** 签发时间（毫秒） */
    private Long issuedAt;
}
