package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 企业微信ExternalCustomerRelationCreateReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationCreateReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationCreateReqVo.orgBindId}")
    private Long orgBindId;
    /**
     * 企微外部联系人镜像ID。
     */
    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationCreateReqVo.externalCustomerId}")
    private Long externalCustomerId;
    /**
     * ERP档案类型。
     */
    @ApiModelProperty(value = "档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER", required = true)
    @NotBlank(message = "{NotBlank.ExternalCustomerRelationCreateReqVo.archiveType}")
    private String archiveType;
    /**
     * ERP档案ID。
     */
    @ApiModelProperty(value = "ERP档案ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationCreateReqVo.archiveId}")
    private Long archiveId;
    /**
     * ERP档案联系人ID。
     */
    @ApiModelProperty(value = "ERP档案联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationCreateReqVo.archiveContactId}")
    private Long archiveContactId;
}
