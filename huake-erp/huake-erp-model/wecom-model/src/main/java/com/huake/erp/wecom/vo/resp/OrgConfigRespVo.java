package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企业微信OrgConfigRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgConfigRespVo {
    /**
     * 配置主键。
     */
    @ApiModelProperty("企微组织配置ID")
    private Long orgConfigId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty("ERP组织与企微组织绑定ID")
    private Long orgBindId;
    /**
     * 企微成员离职后是否自动禁用ERP用户。
     */
    @ApiModelProperty("企微离职自动禁用ERP用户")
    private Boolean disableErpUserOnWecomExit;
    /**
     * 是否把企微客户跟进人追加为客户分管人。
     */
    @ApiModelProperty("企微跟进人追加为客户分管人")
    private Boolean syncExternalFollowersToCustomerOwner;
    /**
     * 本次开启分管人开关后创建的对账任务ID；未创建时为空。
     */
    @ApiModelProperty("客户分管人对账任务ID")
    private Long customerOwnerReconcileTaskId;
    /**
     * 本次开启离职禁用开关后创建的对账任务ID；未创建时为空。
     */
    @ApiModelProperty("离职账号禁用对账任务ID")
    private Long departedUserDisableTaskId;
}
