package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 企微客户档案关联操作确认提示请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationPromptReqVo {

    @ApiModelProperty(value = "操作类型：ASSOCIATE、CHANGE_PRIMARY、CANCEL_PRIMARY", required = true)
    @NotBlank(message = "{NotBlank.ExternalCustomerRelationPromptReqVo.actionType}")
    private String actionType;

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationPromptReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerRelationPromptReqVo.externalCustomerId}")
    private Long externalCustomerId;

    @ApiModelProperty("档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER，关联操作必填")
    private String archiveType;

    @ApiModelProperty("ERP档案ID，关联操作必填")
    private Long archiveId;

    @ApiModelProperty("ERP档案联系人ID，关联操作必填")
    private Long archiveContactId;

    @ApiModelProperty("关联记录ID，更换或取消主关联必填")
    private Long relationId;
}
