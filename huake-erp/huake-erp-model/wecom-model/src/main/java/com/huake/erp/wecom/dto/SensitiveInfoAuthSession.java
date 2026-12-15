package com.huake.erp.wecom.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 保存在 Redis 中的企微敏感信息 OAuth2 授权会话。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class SensitiveInfoAuthSession implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ERP 组织与企微组织绑定 ID。
     */
    private Long orgBindId;

    /**
     * 使用的企微自建应用配置 ID。
     */
    private Long corpAppId;

    /**
     * 发起授权的 ERP 用户 ID。
     */
    private Long sysUserId;

    /**
     * 发起授权的 ERP 账号 ID。
     */
    private Long accountId;

    /**
     * 管理员预先匹配的企微内部员工 ID。
     */
    private Long internalUserId;

    /**
     * 管理员预先匹配的绑定关系 ID。
     */
    private Long internalUserBindId;

    /**
     * OAuth state。
     */
    private String state;

    /**
     * 会话创建时固定的公网回调基础地址。
     */
    private String callbackBaseUrl;

    /**
     * ERP 租户 ID。
     */
    private Long tenantId;
}
