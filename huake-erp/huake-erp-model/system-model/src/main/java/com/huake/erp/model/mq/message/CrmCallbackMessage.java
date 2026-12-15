package com.huake.erp.model.mq.message;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CRM回调消息VO
 */
@Data
public class CrmCallbackMessage {

    /**
     * 原始消息ID列表
     */
    private List<String> originalMessageIds;

    /**
     * 处理的邮箱地址列表
     */
    private List<String> emails;

    /**
     * 回调状态：SUCCESS-成功, FAILED-失败
     */
    private String status;

    /**
     * 回调时间戳
     */
    private LocalDateTime timestamp;

    /**
     * 回调来源
     */
    private String source;

    /**
     * 错误信息（失败时）
     */
    private String errorMessage;

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 扩展信息
     */
    private String extInfo;
}