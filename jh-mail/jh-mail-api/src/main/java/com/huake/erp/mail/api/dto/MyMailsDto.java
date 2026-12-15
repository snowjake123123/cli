package com.huake.erp.mail.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 我的邮件统计DTO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Getter
@Setter
@Schema(description = "我的邮件统计DTO")
public class MyMailsDto implements Serializable {

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    private Long userId;

    /**
     * 待办权限列表
     */
    @Schema(description = "待办权限列表")
    private String todoPermissionList;
}