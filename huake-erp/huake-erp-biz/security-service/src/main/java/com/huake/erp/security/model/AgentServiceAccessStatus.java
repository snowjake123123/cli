package com.huake.erp.security.model;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * AI Agent 服务三级授权状态
 *
 * @author kian
 * @since 2026-10-20
 */
@Data
@AllArgsConstructor
public class AgentServiceAccessStatus {

    private Boolean tenantAuthorized;

    private Boolean organizationAuthorized;

    private Boolean userAuthorized;

    private Boolean authorized;

    private String message;
}
