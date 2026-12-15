package com.huake.erp.mail.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Set;

/**
 * 邮件数量统计DTO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Getter
@Setter
@Schema(description = "邮件数量统计DTO")
public class MailNumDto implements Serializable {

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    private Long userId;

    /**
     * 组织ID
     */
    @Schema(description = "组织ID")
    private Long orgId;

    /**
     * 邮箱账号ID列表
     */
    @Schema(description = "邮箱账号ID列表")
    private Set<Long> accountIds;
}