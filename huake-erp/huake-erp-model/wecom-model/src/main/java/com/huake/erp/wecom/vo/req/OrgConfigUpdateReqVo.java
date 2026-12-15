package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信OrgConfigUpdateReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgConfigUpdateReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.OrgConfigUpdateReqVo.orgBindId}")
    private Long orgBindId;
    /**
     * 企微成员离职后是否自动禁用已手工匹配的ERP用户。
     */
    @ApiModelProperty(value = "企微离职自动禁用ERP用户", required = true)
    @NotNull(message = "{NotNull.OrgConfigUpdateReqVo.disableErpUserOnWecomExit}")
    private Boolean disableErpUserOnWecomExit;
    /**
     * 是否把企微客户跟进人追加为CUSTOMER主关联档案分管人。
     */
    @ApiModelProperty(value = "企微跟进人追加为客户分管人", required = true)
    @NotNull(message = "{NotNull.OrgConfigUpdateReqVo.syncExternalFollowersToCustomerOwner}")
    private Boolean syncExternalFollowersToCustomerOwner;
}
