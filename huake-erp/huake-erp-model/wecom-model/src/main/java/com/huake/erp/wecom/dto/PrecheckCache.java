package com.huake.erp.wecom.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 保存在Redis中的企微自建应用预检结果。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class PrecheckCache implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 企业微信CorpID。
     */
    private String corpId;

    /**
     * 企业微信自建应用AgentId。
     */
    private Long agentId;

    /**
     * 暂存的自建应用Secret密文。
     */
    private String secretCiphertext;

    /**
     * 企微企业名称。
     */
    private String corpName;

    /**
     * 企微自建应用名称。
     */
    private String agentName;

    /**
     * 权限与可见范围预检结果JSON。
     */
    private String capabilityJson;

    /**
     * 发起预检的ERP租户ID。
     */
    private Long tenantId;

    /**
     * 发起预检的ERP用户ID。
     */
    private Long createBy;
}
