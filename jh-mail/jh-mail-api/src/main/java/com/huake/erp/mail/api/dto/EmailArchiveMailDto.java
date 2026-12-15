package com.huake.erp.mail.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 档案邮件查询DTO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Getter
@Setter
@Schema(description = "档案邮件查询DTO")
public class EmailArchiveMailDto implements Serializable {

    /**
     * 档案id集合
     */
    @Schema(description = "档案id集合")
    private List<Long> archiveIdList;

    /**
     * 用户id集合
     */
    @Schema(description = "用户id集合")
    private List<Long> accountIdList;

    /**
     * 组织ID
     */
    @Schema(description = "组织ID")
    private Long orgId;

    /**
     * 关键字
     */
    @Schema(description = "关键字")
    private String keyword;
}