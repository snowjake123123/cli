package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微组织绑定概览请求参数。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
public class OrgBindOverviewReqVo {

    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织与企微组织绑定ID", required = true)
    @NotNull(message = "{NotNull.OrgBindOverviewReqVo.orgBindId}")
    private Long orgBindId;
}
