package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 企业微信StartSyncReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class StartSyncReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.StartSyncReqVo.orgBindId}")
    private Long orgBindId;
    /**
     * 同步任务类型：2人工全量、3定时增量、5离职资产同步、
     * 6客户分管人对账、7离职账号禁用对账。
     */
    @ApiModelProperty("任务类型：2人工全量、3定时增量、5离职资产同步、6客户分管人对账、7离职账号禁用对账")
    private Integer taskType;
}
