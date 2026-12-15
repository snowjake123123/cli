package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 企业微信OwnershipSyncReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OwnershipSyncReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.OwnershipSyncReqVo.orgBindId}")
    private Long orgBindId;
    /**
     * 企微外部联系人镜像ID。
     */
    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.OwnershipSyncReqVo.externalCustomerId}")
    private Long externalCustomerId;
    /**
     * 选定的企微内部员工镜像记录ID。
     */
    @ApiModelProperty(value = "企微内部员工ID", required = true)
    @NotNull(message = "{NotNull.OwnershipSyncReqVo.internalUserId}")
    private Long internalUserId;
    /**
     * ERP档案类型，例如CUSTOMER。
     */
    @ApiModelProperty(value = "ERP档案类型", required = true)
    @NotBlank(message = "{NotBlank.OwnershipSyncReqVo.archiveType}")
    private String archiveType;
    /**
     * ERP档案主键ID。
     */
    @ApiModelProperty(value = "ERP档案ID", required = true)
    @NotNull(message = "{NotNull.OwnershipSyncReqVo.archiveId}")
    private Long archiveId;
}
